import json
from pathlib import Path

from click.testing import CliRunner

from generate_eob_sample import main
from idr_model.claim_type_codes import (
    ADJUDICATED_PROFESSIONAL_CARRIER_NCH_CDS,
    ADJUDICATED_PROFESSIONAL_DME_NCH_CDS,
    FISS_SS_CDS,
    INSTITUTIONAL_HHA_NCH_CD,
    INSTITUTIONAL_HOSPICE_NCH_CD,
    INSTITUTIONAL_INPATIENT_NCH_CD,
    INSTITUTIONAL_OUTPATIENT_NCH_CD,
    INSTITUTIONAL_SNF_NCH_CDS,
    MCS_SS_CDS,
    PHARMACY_CDS,
)

PROJECT_ROOT = Path(__file__).resolve().parents[3]
SOURCE_DIR_SAMPLES_PATH: Path = PROJECT_ROOT / "bfd-pipeline-idr" / "test_samples_server"
SOURCE_DIR_SAMPLES: str = str(SOURCE_DIR_SAMPLES_PATH)


def test_generate_eob_sample_base() -> None:
    sample_clm_uniq_id = "4146709784142"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "samhsa"),
            "--output-directory",
            "out-test",
        ],
    )
    assert result.exit_code == 0
    output_file = Path("out-test/eob-inpatient-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in INSTITUTIONAL_INPATIENT_NCH_CD


def test_generate_eob_sample_institutional_outpatient() -> None:
    sample_clm_uniq_id = "1071939711294"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            SOURCE_DIR_SAMPLES,
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-outpatient-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in INSTITUTIONAL_OUTPATIENT_NCH_CD


def test_generate_eob_sample_institutional_hospice() -> None:
    sample_clm_uniq_id = "7026678960101"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "hospice"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-hospice-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in INSTITUTIONAL_HOSPICE_NCH_CD


def test_generate_eob_sample_institutional_snf() -> None:
    sample_clm_uniq_id = "6288598524935"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "samhsa"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-snf-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in INSTITUTIONAL_SNF_NCH_CDS


def test_generate_eob_sample_institutional_hha() -> None:
    sample_clm_uniq_id = "1071939711295"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            SOURCE_DIR_SAMPLES,
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-hha-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in INSTITUTIONAL_HHA_NCH_CD


def test_generate_eob_sample_institutional_fiss() -> None:
    sample_clm_uniq_id = "1071939711297"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            SOURCE_DIR_SAMPLES,
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-fiss-ss.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in FISS_SS_CDS


def test_generate_eob_sample_pharmacy() -> None:
    sample_clm_uniq_id = "5213363418309"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "part_d"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-pharmacy.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in PHARMACY_CDS


def test_generate_eob_sample_carrier() -> None:
    sample_clm_uniq_id = "3351266481402"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "professional"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-carrier-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in ADJUDICATED_PROFESSIONAL_CARRIER_NCH_CDS


def test_generate_eob_sample_carrier_dme() -> None:
    sample_clm_uniq_id = "6647624169509"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "samhsa"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-dme-nch.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in ADJUDICATED_PROFESSIONAL_DME_NCH_CDS


# this test is pointed at test_sample2 because test sample 1 does not have mcs claims
def test_generate_eob_sample_carrier_mcs() -> None:
    sample_clm_uniq_id = "3351266481403"
    result = CliRunner().invoke(
        main,
        [
            "--clm-uniq-id",
            sample_clm_uniq_id,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "professional"),
            "--output-directory",
            "out-test",
        ],
    )

    assert result.exit_code == 0
    output_file = Path("out-test/eob-carrier-mcs-ss.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["CLM_UNIQ_ID"] == sample_clm_uniq_id
    assert int(result_data["CLM_TYPE_CD"]) in MCS_SS_CDS
