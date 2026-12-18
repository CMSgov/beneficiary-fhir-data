import sys
import tempfile
import zipfile
from pathlib import Path
from typing import Any, cast

import click

from synthetic_data_generator.shared_options import SnowflakeGeneratorOptions, common_options
from synthetic_data_generator.snowflake_session import create_snowflake_session


def _build_generator_zip(output_dir: Path) -> str:
    project_dir = Path(__file__).resolve().parent.parent
    src_dir = project_dir / "src"
    apps_dir = project_dir.parent
    common_dir = apps_dir / "utils" / "model-common" / "src" / "model_common"

    generator_dir = src_dir / "synthetic_data_generator"
    security_labels_path = apps_dir / "bfd-server-ng/src/main/resources/security_labels.yml"
    sushi_dir = project_dir / "sushi/fsh-generated/resources"
    ansi_sgntr_path = project_dir / "sample-data/SYNTHETIC_CLM_ANSI_SGNTR.csv"
    output_zip_path = output_dir / "synthetic_data_generator.zip"

    with zipfile.ZipFile(output_zip_path, "w", zipfile.ZIP_DEFLATED) as zipf:
        for pkg_dir in (generator_dir, common_dir):
            for root, _, files in pkg_dir.walk():
                for file in files:
                    full_path = Path(root) / file
                    zipf.write(full_path, full_path.relative_to(pkg_dir.parent).as_posix())

        zipf.write(security_labels_path, "synthetic_data_generator/security_labels.yml")
        zipf.write(ansi_sgntr_path, "synthetic_data_generator/SYNTHETIC_CLM_ANSI_SGNTR.csv")

        for root, _, files in sushi_dir.walk():
            for file in files:
                full_path = Path(root) / file
                zipf.write(
                    full_path,
                    f"synthetic_data_generator/{full_path.relative_to(project_dir).as_posix()}",
                )
    return str(output_zip_path)


@click.command
@common_options
def main(**kwargs: Any) -> None:  # noqa: ANN401
    options = SnowflakeGeneratorOptions.model_validate(kwargs)

    if options.min_claims > options.max_claims:
        raise click.UsageError(
            f"min claims value of {options.min_claims} is greater than"
            f"max claims value of {options.max_claims}"
        )

    session = create_snowflake_session()
    db_name = (session.get_current_database() or "").replace('"', "")
    schema_name = (session.get_current_schema() or "").replace('"', "")

    session.sql(f"create or replace stage {db_name}.{schema_name}.generator_files_stage").collect()
    print("Uploading synthetic generator code...")
    with tempfile.TemporaryDirectory() as tmp_dir:
        zip_file = _build_generator_zip(Path(tmp_dir))
        put_result = session.file.put(
            zip_file,
            f"@{db_name}.{schema_name}.generator_files_stage",
            auto_compress=False,
        )
    print(f"Upload Status: {put_result[0].status}")

    print("Creating/Updating stored procedure...")
    # Pin to Snowflake's latest supported Python runtime 3.14.xw
    session.sql(f"""
        CREATE OR REPLACE PROCEDURE {db_name}.{schema_name}.generate_synthetic_data(options VARIANT)
        RETURNS VARIANT
        LANGUAGE PYTHON
        VOLATILE
        RUNTIME_VERSION = '3.14'
        IMPORTS = ('@{db_name}.{schema_name}.generator_files_stage/synthetic_data_generator.zip')
        PACKAGES = (
            'snowflake-snowpark-python',
            'click',
            'tqdm',
            'pydantic',
            'faker',
            'pandas'
        )
        HANDLER = 'synthetic_data_generator.generator_sproc_handler.generate_synthetic_data'
        EXECUTE AS OWNER
    """).collect()

    # Set LOG_LEVEL so Snowflake can hook our logging into an event table
    session.sql("ALTER PROCEDURE generate_synthetic_data(VARIANT) SET LOG_LEVEL = 'INFO'").collect()
    event_table = f"{db_name}.CMS_VDM_VIEW_MDCR_PRD.procedure_event_table"
    session.sql(f"CREATE EVENT TABLE IF NOT EXISTS {event_table}").collect()
    session.sql(f"ALTER DATABASE {db_name} SET EVENT_TABLE = {event_table}").collect()
    # Delete old logs from event table or else they'll grow and will be permanently retained
    session.sql(
        f"DELETE FROM {event_table} WHERE TIMESTAMP < DATEADD('day', -90, CURRENT_TIMESTAMP())"
    ).collect()

    # Check if an instance of the synthetic data generator stored procedure is already running
    # before executing
    active_sproc = session.sql("""
        SELECT COUNT(*) as ACTIVE_COUNT
        FROM table(information_schema.query_history())
        WHERE execution_status = 'RUNNING'
            AND query_text ILIKE 'CALL generate_synthetic_data%'
    """).collect()

    if cast(int, active_sproc[0]["ACTIVE_COUNT"]) > 0:
        print(
            "ABORTED: The synthetic data generator stored procedure is already running. "
            "Please wait for the current run to complete before launching another. "
            "Verify completion by reviewing the logs in the event table."
        )
        sys.exit(1)

    print("Running stored procedure to generate synthetic data...")
    # Snowpark can't handle Enum objects (BeneSkMode), only primitives so we use JSON primitives
    # here so Snowpark can handle it as a VARIANT
    session.call(
        f"{db_name}.{schema_name}.generate_synthetic_data",
        options.model_dump(mode="json"),
    )
    print("Finished!")


if __name__ == "__main__":
    main()
