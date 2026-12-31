import datetime
import logging
import random
import subprocess
import sys
from collections.abc import Iterator
from itertools import chain
from pathlib import Path
from typing import Any

import click
import tqdm
from faker import Faker

from model_common.synthetic_files import (
    SYNTHETIC_BENE_CMBND_DUAL_MDCR,
    SYNTHETIC_BENE_CMBND_LIS,
    SYNTHETIC_BENE_HSTRY,
    SYNTHETIC_BENE_MAPD_ENRLMT,
    SYNTHETIC_BENE_MAPD_ENRLMT_RX,
    SYNTHETIC_BENE_MBI_ID,
    SYNTHETIC_BENE_MDCR_ENTLMT,
    SYNTHETIC_BENE_MDCR_ENTLMT_RSN,
    SYNTHETIC_BENE_MDCR_STUS,
    SYNTHETIC_BENE_TP,
    SYNTHETIC_BENE_XREF,
    SYNTHETIC_CNTRCT_PBP_CNTCT,
    SYNTHETIC_CNTRCT_PBP_NUM,
)
from synthetic_data_generator.generator_util import (
    GeneratorUtil,
    output_table_contains_by_bene_sk,
    probability,
)
from synthetic_data_generator.load_synthetic_output import (
    BeneSkMode,
    CsvWriter,
    OutputDestinationWriter,
    SnowflakeWriter,
)
from synthetic_data_generator.row_adapter import RowAdapter
from synthetic_data_generator.shared_options import common_options, ensure_directory_exists

logger = logging.getLogger(__name__)

fake = Faker()

available_given_names = [
    "Alex",
    "Frankie",
    "Joey",
    "Caroline",
    "Kartoffel",
    "Elmo",
    "Abby",
    "Snuffleupagus",
    "Bandit",
    "Bluey",
    "Bingo",
    "Chilli",
    "Le Petit Prince",
]
available_family_names = ["Erdapfel", "Heeler", "Coffee", "Jones", "Smith", "Sheep"]

# NOTE: Add a table here if it's keyed by BENE_SK.
PATIENT_TABLES: tuple[str, ...] = (
    SYNTHETIC_BENE_MBI_ID,
    SYNTHETIC_BENE_MDCR_STUS,
    SYNTHETIC_BENE_MDCR_ENTLMT_RSN,
    SYNTHETIC_BENE_MDCR_ENTLMT,
    SYNTHETIC_BENE_TP,
    SYNTHETIC_BENE_XREF,
    SYNTHETIC_BENE_CMBND_DUAL_MDCR,
    SYNTHETIC_BENE_MAPD_ENRLMT,
    SYNTHETIC_BENE_MAPD_ENRLMT_RX,
    SYNTHETIC_BENE_CMBND_LIS,
)
# NOTE: Add a table here if it's a reference table that needs to be loaded up front before patient
# batching begins. For example, if regenerating CSV files then BENE_HSTRY is needed for
# BENE_SK lookups. You can also add a table here if it's standalone like CNTRCT_PBP_NUM
# and CNTRCT_PBP_CNTCT so they're independent of batching since they're a fixed amount.
DEPENDENCY_TABLES: tuple[str, ...] = (
    SYNTHETIC_BENE_HSTRY,
    SYNTHETIC_CNTRCT_PBP_NUM,
    SYNTHETIC_CNTRCT_PBP_CNTCT,
)


def regenerate_static_tables(generator: GeneratorUtil, files: dict[str, list[RowAdapter]]) -> None:
    # "Generate" (extend, really) existing rows in all but the "root" table for patient (BENE_HSTRY)
    # to ensure existing rows remain idempotent in the output whilst allowing new fields to be added
    logger.info("Regenerating/updating %s...", ", ".join(k for k, v in files.items() if v))

    for bene_mbi_id_row in files[SYNTHETIC_BENE_MBI_ID]:
        # BENE_MBI_ID is a special case in that its generation function mutates both its own output
        # table and the BENE_HSTRY table. The function has special case logic (a hack) to handle the
        # regeneration case so that only the BENE_MBI_ID table is mutated here. This is also why the
        # "patient" is an empty RowAdapter. A proper implementation would do something different
        # here.
        generator.gen_mbis_for_patient(
            patient=RowAdapter({}), num_mbis=1, initial_mbi_obj=bene_mbi_id_row
        )

    for bene_stus_row in files[SYNTHETIC_BENE_MDCR_STUS]:
        generator.generate_bene_stus(
            stus_row=bene_stus_row,
            medicare_start_date=bene_stus_row["MDCR_STUS_BGN_DT"],
            medicare_end_date=bene_stus_row["MDCR_STUS_END_DT"],
            mdcr_stus_cd=bene_stus_row["BENE_MDCR_STUS_CD"],
        )

    for bene_entlmt_rsn_row in files[SYNTHETIC_BENE_MDCR_ENTLMT_RSN]:
        generator.generate_bene_entlmnt_rsn(
            rsn_row=bene_entlmt_rsn_row,
            medicare_start_date=bene_entlmt_rsn_row["BENE_RNG_BGN_DT"],
            medicare_end_date=bene_entlmt_rsn_row["BENE_RNG_END_DT"],
        )

    for bene_entlmt_row in files[SYNTHETIC_BENE_MDCR_ENTLMT]:
        generator.generate_bene_entlmt(
            entlmt_row=bene_entlmt_row,
            medicare_start_date=bene_entlmt_row["BENE_RNG_BGN_DT"],
            medicare_end_date=bene_entlmt_row["BENE_RNG_END_DT"],
            coverage_type=bene_entlmt_row["BENE_MDCR_ENTLMT_TYPE_CD"],
        )

    for bene_tp_row in files[SYNTHETIC_BENE_TP]:
        generator.generate_bene_tp(
            tp_row=bene_tp_row,
            medicare_start_date=bene_tp_row["BENE_RNG_BGN_DT"],
            medicare_end_date=bene_tp_row["BENE_RNG_END_DT"],
            buy_in_cd=bene_tp_row["BENE_BUYIN_CD"],
            coverage_type=bene_tp_row["BENE_TP_TYPE_CD"],
        )

    for bene_dual_row in files[SYNTHETIC_BENE_CMBND_DUAL_MDCR]:
        generator.generate_bene_dual(
            dual_row=bene_dual_row,
            dual_start_date=bene_dual_row["BENE_MDCD_ELGBLTY_BGN_DT"],
            dual_end_date=bene_dual_row["BENE_MDCD_ELGBLTY_END_DT"],
            dual_status_cd=bene_dual_row["BENE_DUAL_STUS_CD"],
            dual_type_cd=bene_dual_row["BENE_DUAL_TYPE_CD"],
            medicaid_state_cd=bene_dual_row["GEO_USPS_STATE_CD"],
        )

    for bene_mapd_enrlmt_row in files[SYNTHETIC_BENE_MAPD_ENRLMT]:
        generator.generate_bene_mapd_enrlmt(enrollment_row=bene_mapd_enrlmt_row)

    for bene_mapd_enrlmt_rx_row in files[SYNTHETIC_BENE_MAPD_ENRLMT_RX]:
        generator.generate_bene_mapd_enrlmt_rx(
            rx_row=bene_mapd_enrlmt_rx_row,
            contract_pbp_sk=bene_mapd_enrlmt_rx_row["CNTRCT_PBP_SK"],
            contract_num=bene_mapd_enrlmt_rx_row["BENE_CNTRCT_NUM"],
            pbp_num=bene_mapd_enrlmt_rx_row["BENE_PBP_NUM"],
        )

    for bene_lis_row in files[SYNTHETIC_BENE_CMBND_LIS]:
        generator.generate_bene_lis_cmbnd(lis_row=bene_lis_row)

    for patient_xref_row in files[SYNTHETIC_BENE_XREF]:
        generator.generate_bene_xref(
            bene_xref=patient_xref_row,
            new_bene_sk=patient_xref_row["BENE_SK"],
            old_bene_sk=int(patient_xref_row["BENE_XREF_SK"]),
        )

    logger.info("Finished regenerating/updating all files")


def _get_new_patient_batches(
    patients: int, batch_size: int
) -> Iterator[tuple[list[RowAdapter], dict[str, dict[str, Any]]]]:
    for i in range(0, patients, batch_size):
        chunk = min(batch_size, patients - i)
        yield [RowAdapter({}) for _ in range(chunk)], {}


def _get_existing_patient_batches(
    generator: GeneratorUtil,
    writer: CsvWriter | SnowflakeWriter,
    files: dict[str, list[RowAdapter]],
    patient_tables: list[str],
    batch_size: int,
    bene_sk_mode: BeneSkMode,
) -> Iterator[tuple[list[RowAdapter], dict[str, dict[str, Any]]]]:
    for bene_sks in writer.get_bene_sks(
        batch_size=batch_size, bene_sk_mode=bene_sk_mode, files=files
    ):
        existing = writer.get_patient_batch(bene_sks, patient_tables, files)
        regenerate_static_tables(generator, existing)

        mbi_id_rows = {row["BENE_MBI_ID"]: row.kv for row in existing[SYNTHETIC_BENE_MBI_ID]}
        yield existing[SYNTHETIC_BENE_HSTRY], mbi_id_rows


def load_inputs(
    patients: int,
    force_ztm: bool,
    batch_size: int,
    truncate: bool,
    writer: CsvWriter | SnowflakeWriter,
    paths: tuple[Path, ...] = (),
    exclude_empty: bool = False,
    bene_sk_mode: BeneSkMode = BeneSkMode.BENE_HSTRY,
) -> None:
    if truncate:
        writer.truncate_tables([*PATIENT_TABLES, *DEPENDENCY_TABLES])

    generator = GeneratorUtil(writer.id_gen)
    files = writer.load_files(
        files={table: [] for table in PATIENT_TABLES}, paths=paths, exclude_empty=exclude_empty
    )
    dependency_files = writer.load_files(
        files={table: [] for table in DEPENDENCY_TABLES}, paths=paths, exclude_empty=exclude_empty
    )

    # These contract tables are independent of batching since they're a fixed amount
    # at least for now
    _generate_contracts(generator, writer, dependency_files)

    # BENE_HSTRY is needed in files for BENE_SK lookup and batching for the CSV flow only
    files[SYNTHETIC_BENE_HSTRY] = dependency_files[SYNTHETIC_BENE_HSTRY]

    generate_only_new_patients = patients > 0 and (truncate or not paths)
    # In the regeneration flow, we want to be able to support adding new patient rows on top of the
    # regenerated data as an option
    batches = (
        _get_new_patient_batches(patients, batch_size)
        if generate_only_new_patients
        else chain(
            _get_existing_patient_batches(
                generator, writer, files, list(PATIENT_TABLES), batch_size, bene_sk_mode
            ),
            _get_new_patient_batches(patients, batch_size),
        )
    )

    for patient_rows, mbi_id_rows in batches:
        _generate_patients_batch(generator, patient_rows, mbi_id_rows, force_ztm)
        generator.flush_batch(writer)

    logger.info("Patient data generation complete!")


def _generate_patients_batch(
    generator: GeneratorUtil,
    patients: list[RowAdapter],
    patient_mbi_id_rows: dict[str, dict[str, Any]],
    force_ztm: bool,
) -> None:
    for patient in tqdm.tqdm(patients):
        generator.create_base_patient(patient)
        patient["BENE_1ST_NAME"] = random.choice(available_given_names)
        if probability(0.5):
            patient["BENE_MIDL_NAME"] = random.choice(available_given_names)
        patient["BENE_LAST_NAME"] = random.choice(available_family_names)
        dob = generator.fake.date_of_birth(minimum_age=45)
        patient["BENE_BRTH_DT"] = str(dob)
        ssn_prefix = random.choices(
            ["000", "666", str(random.randint(900, 999))], weights=[1, 1, 100]
        )[0]
        patient["BENE_SSN_NUM"] = ssn_prefix + "".join(
            [str(random.randint(0, 9)) for _ in range(6)]
        )
        if probability(0.2):
            # death!
            death_date = generator.fake.date_between_dates(
                datetime.date(year=2020, month=1, day=1), datetime.date.today()
            )
            patient["BENE_DEATH_DT"] = str(death_date)
            patient["BENE_VRFY_DEATH_DAY_SW"] = "Y" if probability(0.5) else "N"
        patient["BENE_SEX_CD"] = str(random.randint(1, 2))
        patient["BENE_RACE_CD"] = random.choice(["~", "0", "1", "2", "3", "4", "5", "6", "7", "8"])

        pt_bene_sk = generator.gen_bene_sk()
        patient["BENE_SK"] = str(pt_bene_sk)
        patient["BENE_XREF_EFCTV_SK"] = str(pt_bene_sk)
        patient["BENE_XREF_SK"] = patient["BENE_XREF_EFCTV_SK"]

        patient_static_mbi_row = patient_mbi_id_rows.get(patient.get("BENE_MBI_ID"))
        if not patient_static_mbi_row:
            # If the patient has no corresponding static MBIs and is loaded from a file (static) we
            # generate a single MBI ID to ensure a static table size, otherwise (if the patient is
            # totally generated) we generate upto 4 MBIs (n - 1 being obsolete)
            num_mbis = (
                1
                if (patient.loaded_from_file and not force_ztm)
                else random.choices([1, 2, 3, 4], weights=[0.8, 0.14, 0.05, 0.01])[0]
            )
            generator.gen_mbis_for_patient(patient, num_mbis)

        generator.generate_coverages(patient=patient, force_ztm=force_ztm)

        # pt c / d data
        # 50% of the time, generate part C
        # 25% of time, PDP only
        # 25% of time, no part C or D.
        if (not patient.loaded_from_file or force_ztm) and probability(0.5):
            initial_kv_template = {"BENE_SK": patient["BENE_SK"]}

            if not output_table_contains_by_bene_sk(
                table=generator.bene_mapd_enrlmt,
                for_file=SYNTHETIC_BENE_MAPD_ENRLMT,
                bene_sk=patient["BENE_SK"],
            ):
                contract_pbp_sk, contract_num, pbp_num = generator.generate_bene_mapd_enrlmt(
                    enrollment_row=RowAdapter(initial_kv_template.copy()),
                    pdp_only=probability(0.5),
                )
                generator.generate_bene_mapd_enrlmt_rx(
                    rx_row=RowAdapter(initial_kv_template.copy()),
                    contract_pbp_sk=contract_pbp_sk,
                    contract_num=contract_num,
                    pbp_num=pbp_num,
                )

            # We don't need to check !force_ztm or loaded_from_file because this is unreachable if
            # any of those are true
            if probability(0.5) and not output_table_contains_by_bene_sk(
                table=generator.bene_lis_cmbnd,
                for_file=SYNTHETIC_BENE_CMBND_LIS,
                bene_sk=patient["BENE_SK"],
            ):
                generator.generate_bene_lis_cmbnd(RowAdapter(initial_kv_template.copy()))

        if (not patient.loaded_from_file or force_ztm) and probability(0.05):
            # Exclude rows from the original patient that will be modified so that RowAdapter does
            # not ignore those changes
            prior_patient = RowAdapter(
                {
                    k: v
                    for k, v in patient.kv.items()
                    if k
                    not in {
                        "BENE_SK",
                        "IDR_LTST_TRANS_FLG",
                        "IDR_TRANS_OBSLT_TS",
                        "IDR_TRANS_EFCTV_TS",
                        "IDR_INSRT_TS",
                        "IDR_UPDT_TS",
                    }
                }
            )
            pt_bene_sk = generator.gen_bene_sk()
            prior_patient["BENE_SK"] = str(pt_bene_sk)
            prior_patient["IDR_LTST_TRANS_FLG"] = "Y"
            # 90% of the time we want the historical patient to have a different MBI than the
            # current patient as this is by far the most common case in prod data
            if probability(0.9):
                generator.gen_mbis_for_patient(patient=prior_patient, num_mbis=1)

            bene_xref = RowAdapter({})
            generator.generate_bene_xref(
                bene_xref=bene_xref, new_bene_sk=patient["BENE_SK"], old_bene_sk=pt_bene_sk
            )

            generator.set_timestamps(prior_patient, datetime.date(year=2017, month=5, day=20))

            # Override the obsolete timestamp to be in the past year instead of future
            past_year_date = datetime.date.today() - datetime.timedelta(
                days=random.randint(30, 365)
            )
            # We update the underlying dict to avoid RowAdapter ignoring the change
            prior_patient.kv["IDR_TRANS_OBSLT_TS"] = f"{past_year_date}T00:00:00.000000"

            generator.bene_hstry_table.append(prior_patient.kv)

        generator.bene_hstry_table.append(patient.kv)

    logger.info("Done generating %d patients", len(patients))


def _generate_contracts(
    generator: GeneratorUtil,
    writer: OutputDestinationWriter,
    files: dict[str, list[RowAdapter]],
    amount: int = 10,
) -> None:
    existing_contracts = writer.get_rows(SYNTHETIC_CNTRCT_PBP_NUM, files)
    existing_contacts = writer.get_rows(SYNTHETIC_CNTRCT_PBP_CNTCT, files)
    contract_pbp_nums, contract_pbp_contacts = generator.gen_contract_plan(
        amount=amount,
        init_contract_pbp_nums=existing_contracts,
        init_contract_pbp_contacts=existing_contacts,
    )
    generator.export_table(contract_pbp_nums, SYNTHETIC_CNTRCT_PBP_NUM, writer=writer)

    generator.export_table(
        contract_pbp_contacts,
        SYNTHETIC_CNTRCT_PBP_CNTCT,
        writer=writer,
    )


@click.command(help="Generate synthetic patient data")
@common_options
@click.option(
    "--out-dir",
    type=click.Path(file_okay=False, path_type=Path),
    default=Path("./out"),
    show_default=True,
    callback=ensure_directory_exists,
    help="Directory to write generated CSV files to.",
)
@click.argument("paths", nargs=-1, type=click.Path(exists=True))
def main(
    patients: int,
    claims: bool,
    exclude_empty: bool,
    bene_sk_mode: BeneSkMode,
    force_ztm: bool,
    truncate: bool,
    batch_size: int,
    paths: tuple[Path, ...],
    out_dir: Path,
    overwrite: str | None = None,
    **kwargs: Any,  # noqa: ANN401, ARG001
) -> None:
    load_inputs(
        patients=patients,
        force_ztm=force_ztm,
        batch_size=batch_size,
        truncate=truncate,
        paths=paths,
        exclude_empty=exclude_empty,
        bene_sk_mode=bene_sk_mode,
        writer=CsvWriter(out_dir=out_dir, overwrite_fields=overwrite),
    )

    if claims:
        print("Generating claims for generated benes")
        try:
            current_dir = Path(__file__).resolve().parent
            claims_generator = str(current_dir / "claims_generator.py")

            # If input paths were provided then this is a regeneration so we pass the paths directly
            # to claims_generator so it can regenerate existing claims.
            # If no paths were provided then we're generating data from scratch so pass only the
            # freshly generated BENE_HSTRY and CNTRCT_PBP_NUM to prevent disconnected claims from
            # benes and disconeccted contracts from claims
            input_paths = (
                [str(p) for p in paths]
                if paths
                else [
                    str(out_dir / f"{SYNTHETIC_BENE_HSTRY}.csv"),
                    str(out_dir / f"{SYNTHETIC_CNTRCT_PBP_NUM}.csv"),
                ]
            )

            claims_args = [
                sys.executable,
                claims_generator,
                "--out-dir",
                str(out_dir),
                *input_paths,
            ]
            if overwrite:
                claims_args.extend(["--overwrite", overwrite])

            subprocess.run(
                args=claims_args,
                check=True,
                stdout=sys.stdout,
                stderr=sys.stderr,
            )

            print("Claims generation completed successfully!")
        except subprocess.CalledProcessError as e:
            print(f"Error running claims generator: {e}")
            if e.stderr:
                print("Error output:")
                print(e.stderr)
            sys.exit(1)


if __name__ == "__main__":
    main()
