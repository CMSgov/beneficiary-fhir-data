import os
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from concurrent.futures._base import Future
from dataclasses import dataclass
from datetime import date, datetime, time
from decimal import Decimal
from pathlib import Path
from uuid import UUID

import psycopg
from psycopg import sql
from psycopg.connection import Connection
from psycopg.cursor import Cursor
from psycopg.rows import DictRow, TupleRow, dict_row
from syrupy.assertion import SnapshotAssertion
from testcontainers.community.postgres import PostgresContainer

from idr_pipeline import Executor, run
from idr_pipeline.extractor import PostgresExecutor
from idr_pipeline.load_partition import LoadType
from idr_pipeline.load_synthetic import load_from_csv
from idr_pipeline.logger_config import configure_logger
from idr_pipeline.model.base_model import LoadMode, Source
from idr_pipeline.parallel_executor import MultiprocessingExecutor, MultithreadingExecutor
from idr_pipeline.settings import SETTINGS

SCHEMA_NAME = "idr"

# These tables are not part of the data uploaded and are used for various status tracking
EXCLUDED_TABLES: list[str] = [
    "load_progress",
    "flyway_schema_history",
    "source_load_events",
]

# These are columns that are updated on the fly and cannot be tested against runs
EXCLUDED_COLUMN: dict[str, list[str]] = {
    "beneficiary": [
        "bfd_part_a_coverage_updated_ts",
        "bfd_part_b_coverage_updated_ts",
        "bfd_part_c_coverage_updated_ts",
        "bfd_part_d_coverage_updated_ts",
        "bfd_part_dual_coverage_updated_ts",
    ],
    "claim_rx": [
        "bfd_claim_updated_ts",
    ],
    "prior_auth": [
        "bfd_created_ts",
        "bfd_updated_ts",
        "resource_id",
    ],
    "prior_auth_item": [
        "bfd_created_ts",
        "bfd_updated_ts",
        "resource_id",
    ],
    "claim_institutional_nch": [
        # any after here are set to be deprecated
        "clm_alowd_chrg_amt",
        "clm_bene_pd_amt",
    ],
}

DIFF_OUTPUT_DIR: Path = Path("snapshot_diffs")


@dataclass
class TableDetail:
    table: str
    primary_keys: str


def _setup_db_config(info: psycopg.ConnectionInfo) -> None:
    os.environ["BFD_DB_ENDPOINT"] = info.host
    os.environ["BFD_DB_PORT"] = str(info.port)
    os.environ["BFD_DB_NAME"] = info.dbname
    os.environ["BFD_DB_USERNAME"] = info.user
    os.environ["BFD_DB_PASSWORD"] = info.password


def _setup_pipeline_environment() -> None:
    # Info level logs obscure the error output when running tests
    # so we want to override this unless the calling process has set this explicitly
    os.environ.setdefault("IDR_LOG_LEVEL", "warning")
    # Prevent user-defined environment variables from overriding the defaults
    os.environ["IDR_BATCH_SIZE"] = "100000"
    os.environ["IDR_TEST_MODE"] = "1"
    os.environ["IDR_MAX_TASKS"] = "4"
    os.environ["BFD_TEST_DATE"] = "2023-04-02"
    os.environ["IDR_PER_BATCH_MIN_CONNECTIONS"] = "1"
    os.environ["IDR_PER_BATCH_MAX_CONNECTIONS"] = "1"
    os.environ["IDR_MIN_CLAIM_NCH_TRANSACTION_DATE"] = SETTINGS.min_claim_nch_transaction_date
    os.environ["IDR_MIN_CLAIM_SS_TRANSACTION_DATE"] = SETTINGS.min_claim_ss_transaction_date
    os.environ["IDR_ENABLE_NPI_TYPE_BACKFILL"] = "1"


def _run_migrator(postgres: PostgresContainer) -> None:
    mvn: str = shutil.which("mvn") or "mvn"
    try:
        subprocess.run(
            f"{mvn} flyway:migrate "
            "-Dflyway.url="
            f"jdbc:postgresql://localhost:{postgres.get_exposed_port(5432)}/{postgres.dbname} "
            f"-Dflyway.user={postgres.username} "
            f"-Dflyway.password={postgres.password} "
            "-Duser.timezone=UTC",
            cwd=Path(__file__).parent.parent.joinpath("../bfd-db-migrator-ng"),
            shell=True,
            capture_output=True,
            check=True,
        )
    except subprocess.CalledProcessError as ex:
        print(ex.output)
        raise


def get_all_tables(conn: Connection[TupleRow]) -> list[TableDetail]:
    cur: Cursor[TupleRow] = conn.execute(
        """
            SELECT
                c.relname AS table_name,
                STRING_AGG(a.attname, ', ' ORDER BY k.n) AS primary_key_columns
            FROM pg_class c
            JOIN pg_namespace n ON n.oid = c.relnamespace
            LEFT JOIN pg_constraint con
                ON con.conrelid = c.oid
                AND con.contype = 'p'
            LEFT JOIN LATERAL UNNEST(con.conkey) WITH ORDINALITY AS k(attnum, n) ON TRUE
            LEFT JOIN pg_attribute a
                ON a.attrelid = c.oid
                AND a.attnum = k.attnum
            WHERE c.relkind IN ('r', 'p')
                AND n.nspname NOT IN ('pg_catalog', 'information_schema')
                AND n.nspname !~ '^pg_toast'
                AND n.nspname = %s
                AND c.relname <> ALL(%s)
            GROUP BY n.nspname, c.relname, con.conname
            ORDER BY n.nspname, c.relname;
            """,
        (SCHEMA_NAME, EXCLUDED_TABLES),
    )
    return [TableDetail(table=row[0], primary_keys=row[1]) for row in cur.fetchall()]


def _column_names(conn: Connection[TupleRow], table: TableDetail) -> list[str]:
    cur: Cursor[TupleRow] = conn.execute(
        """
            SELECT a.attname
            FROM pg_attribute a
            JOIN pg_class c ON c.oid = a.attrelid
            JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE n.nspname = %s
                AND c.relname = %s
                AND a.attnum > 0
                AND NOT a.attisdropped
            ORDER BY a.attnum;
            """,
        (
            SCHEMA_NAME,
            table.table,
        ),
    )
    columns: list[str] = [row[0] for row in cur.fetchall()]
    if table.table in EXCLUDED_COLUMN:
        return [col for col in columns if col not in EXCLUDED_COLUMN[table.table]]
    return columns


def _json_safe(value: object) -> object:
    if isinstance(value, Decimal):
        return str(value)
    if isinstance(value, (datetime, date, time)):
        return value.isoformat()
    if isinstance(value, UUID):
        return str(value)
    return value


def get_table_rows(conn: Connection[TupleRow], table: TableDetail) -> list[dict[str, object]]:
    order_cols: list[str] = [c.strip() for c in table.primary_keys.split(sep=",")]

    query: sql.Composed = sql.SQL(obj="SELECT {columns} FROM {schema_name}.{table}").format(
        columns=sql.SQL(obj=", ").join(sql.Identifier(col) for col in _column_names(conn, table)),
        schema_name=sql.Identifier(SCHEMA_NAME),
        table=sql.Identifier(table.table),
    )
    if order_cols:
        query += sql.SQL(obj=" ORDER BY {}").format(
            sql.SQL(obj=", ").join(sql.Identifier(c) for c in order_cols)
        )

    with conn.cursor(row_factory=dict_row) as cur:
        cur.execute(query)
        rows: list[DictRow] = cur.fetchall()

    return [{k: _json_safe(value=v) for k, v in row.items()} for row in rows]


def _get_executor() -> Executor:
    # Only enable the multithreading executor if a debugger is attached
    # This makes debugging much simpler, but it is also a lot slower
    # So we only want to enable it when necessary
    if "pydevd" in sys.modules:
        return MultithreadingExecutor(max_workers=SETTINGS.max_tasks)
    return MultiprocessingExecutor(max_workers=SETTINGS.max_tasks)


def _reset_db(conn: psycopg.Connection[TupleRow], postgres: PostgresContainer) -> None:
    conn.execute(
        """
        DO $$ DECLARE
            r RECORD;
        BEGIN
            FOR r IN (SELECT tablename FROM pg_tables WHERE schemaname = 'idr') LOOP
                EXECUTE 'DROP TABLE idr.' || quote_ident(r.tablename) || ' CASCADE';
            END LOOP;

            FOR r IN (
                SELECT tablename FROM pg_tables WHERE schemaname = 'cms_vdm_view_mdcr_prd'
            ) LOOP
                EXECUTE 'DROP TABLE cms_vdm_view_mdcr_prd.'
                    || quote_ident(r.tablename)
                    || ' CASCADE';
            END LOOP;

            FOR r IN (
                SELECT tablename FROM pg_tables
                WHERE schemaname = 'cms_edp_view_cvm_prau_prd'
            ) LOOP
                EXECUTE 'DROP TABLE cms_edp_view_cvm_prau_prd.'
                    || quote_ident(r.tablename)
                    || ' CASCADE';
            END LOOP;
        END $$;
        """
    )
    conn.commit()

    with Path(__file__).parent.parent.joinpath("./mock-idr.sql").open() as f:
        conn.execute(f.read())  # type: ignore
    conn.commit()
    _run_migrator(postgres)


def _test_snap(
    postgres_db: tuple[PostgresContainer, str], db_snapshot: SnapshotAssertion, directory: str
) -> None:
    _setup_pipeline_environment()
    configure_logger()
    postgres, conninfo = postgres_db
    _run_migrator(postgres=postgres)
    with psycopg.connect(conninfo=conninfo) as conn:
        _reset_db(conn=conn, postgres=postgres)
        sample_dir: Path = Path(__file__).parent.parent.joinpath(f"./{directory}")
        print(f"loading: {sample_dir}")
        load_from_csv(extractor=PostgresExecutor(conn), src_folder=str(sample_dir))
        _setup_db_config(info=conn.info)
        run(
            source=Source.POSTGRES,
            load_mode=LoadMode.SYNTHETIC,
            load_type=LoadType.INITIAL,
            executor=_get_executor(),
            job_id=1,
        )
        tables: list[TableDetail] = get_all_tables(conn=conn)
        assert tables, "Expected get_all_tables to return at least one table"

        for table in sorted(tables, key=lambda t: t.table):
            data: list[dict[str, object]] = get_table_rows(conn=conn, table=table)
            assert data == db_snapshot(name=f"{table.table}")


def _test_for_all_values(postgres_db: tuple[PostgresContainer, str], directory: str) -> None:
    _setup_pipeline_environment()
    configure_logger()
    postgres, conninfo = postgres_db
    _run_migrator(postgres=postgres)
    with psycopg.connect(conninfo=conninfo) as conn:
        _reset_db(conn=conn, postgres=postgres)
        sample_dir: Path = Path(__file__).parent.parent.joinpath(f"./{directory}")
        print(f"loading: {sample_dir}")
        load_from_csv(extractor=PostgresExecutor(conn), src_folder=str(sample_dir))
        _setup_db_config(info=conn.info)
        run(
            source=Source.POSTGRES,
            load_mode=LoadMode.SYNTHETIC,
            load_type=LoadType.INITIAL,
            executor=_get_executor(),
            job_id=1,
        )
        tables: list[TableDetail] = get_all_tables(conn=conn)
        assert tables, "Expected get_all_tables to return at least one table"
        for table in sorted(tables, key=lambda t: t.table):
            _check_fields(conn=conn, table=table)


def _check_fields(conn: Connection[TupleRow], table: TableDetail) -> None:
    empty_cols: list[str] = []
    for col in _column_names(conn, table):
        query = sql.SQL(
            """SELECT count(*) AS row_count
            FROM {schema_name}.{table}
            WHERE {col} IS NOT NULL AND TRIM(CAST({col} AS text)) != ''"""
        ).format(
            schema_name=sql.Identifier(SCHEMA_NAME),
            table=sql.Identifier(table.table),
            col=sql.Identifier(col),
        )
        with conn.cursor(row_factory=dict_row) as cur:
            cur.execute(query)
            row = cur.fetchone()
            if row is None or int(row["row_count"]) == 0:
                empty_cols.append(col)

    assert not empty_cols, (
        f"Table '{SCHEMA_NAME}.{table.table}' has columns with no populated values:\n"
        f"{'\n'.join(empty_cols)}"
    )


def _run_1() -> None:
    run(
        source=Source.POSTGRES,
        load_mode=LoadMode.SYNTHETIC,
        load_type=LoadType.INCREMENTAL,
        executor=_get_executor(),
        job_id=1,
    )


def _run_2() -> None:
    run(
        source=Source.POSTGRES,
        load_mode=LoadMode.SYNTHETIC,
        load_type=LoadType.INITIAL,
        executor=_get_executor(),
        job_id=2,
    )


def _test_load_progress_concurrent(conn: Connection[TupleRow]) -> None:

    cur_job_1: Cursor[TupleRow] = conn.execute("select * from idr.load_progress where job_id = 1")
    rows_job_1: list[TupleRow] = cur_job_1.fetchmany(size=1)
    assert len(rows_job_1[0]) > 0
    cur_job_2: Cursor[TupleRow] = conn.execute("select * from idr.load_progress where job_id = 2")
    rows_job_2: list[TupleRow] = cur_job_2.fetchmany(size=1)
    assert len(rows_job_2[0]) > 0
    # test table counts
    table_count: Cursor[TupleRow] = conn.execute(
        "select DISTINCT table_name from idr.load_progress where job_id = 1"
        " EXCEPT "
        "select DISTINCT table_name from idr.load_progress where job_id = 2"
    )
    table_count_rows: list[TupleRow] = table_count.fetchmany(size=1)
    assert len(table_count_rows) == 0


# Start Tests


def test_snap_pipeline(
    postgres_db: tuple[PostgresContainer, str], db_snapshot: SnapshotAssertion
) -> None:
    _test_snap(postgres_db=postgres_db, db_snapshot=db_snapshot, directory="test_samples_pipeline")


def test_for_all_values(postgres_db: tuple[PostgresContainer, str]) -> None:
    _test_for_all_values(postgres_db=postgres_db, directory="test_samples_pipeline")


def test_concurrent_pipeline_load(postgres_db: tuple[PostgresContainer, str]) -> None:
    print("Test Concurrent Pipelines")
    _setup_pipeline_environment()
    postgres, conninfo = postgres_db
    with psycopg.connect(conninfo=conninfo) as conn:
        sample_dir: Path = Path(__file__).parent.parent.joinpath("./test_samples_pipeline")
        _reset_db(conn, postgres)
        _setup_db_config(conn.info)
        print(f"loading: {sample_dir}")
        load_from_csv(extractor=PostgresExecutor(conn), src_folder=str(sample_dir))
        with ThreadPoolExecutor(max_workers=2) as executor:
            futures: list[Future[None]] = [
                executor.submit(_run_1),
                executor.submit(_run_2),
            ]

            # This will now correctly catch any real pipeline failures
            for future in futures:
                future.result()

        _test_load_progress_concurrent(conn=conn)
