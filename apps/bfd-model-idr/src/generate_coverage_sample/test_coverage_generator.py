import json
from pathlib import Path

from click.testing import CliRunner, Result

from generate_coverage_sample import main

PROJECT_ROOT: Path = Path(__file__).resolve().parents[3]
SOURCE_DIR_SAMPLES_PATH: Path = PROJECT_ROOT / "bfd-pipeline-idr" / "test_samples_server"
SOURCE_DIR_SAMPLES: str = str(SOURCE_DIR_SAMPLES_PATH)


def test_generate_coverage_part_a() -> None:
    sample_bene_sk = "178083966"
    result: Result = CliRunner().invoke(
        cli=main,
        args=[
            "--bene-sk",
            sample_bene_sk,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "part_a_only"),
            "--output-directory",
            "out-test",
            "--parts",
            "A",
        ],
    )

    assert result.exit_code == 0
    output_file: Path = Path("out-test/coverage-ffs-part-A.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["XREF_EFCTV_BENE_SK"] == sample_bene_sk
    assert result_data["coveragePart"] == "A"


def test_generate_coverage_part_b() -> None:
    sample_bene_sk = "365359727"
    result: Result = CliRunner().invoke(
        cli=main,
        args=[
            "--bene-sk",
            sample_bene_sk,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "part_b_only"),
            "--output-directory",
            "out-test",
            "--parts",
            "B",
        ],
    )

    assert result.exit_code == 0
    output_file: Path = Path("out-test/coverage-ffs-part-B.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["XREF_EFCTV_BENE_SK"] == sample_bene_sk
    assert result_data["coveragePart"] == "B"


def test_generate_coverage_part_c() -> None:
    sample_bene_sk = "405764107"
    result: Result = CliRunner().invoke(
        cli=main,
        args=[
            "--bene-sk",
            sample_bene_sk,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "all_coverage"),
            "--output-directory",
            "out-test",
            "--parts",
            "C",
        ],
    )

    assert result.exit_code == 0
    output_file: Path = Path("out-test/coverage-part-C.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["XREF_EFCTV_BENE_SK"] == sample_bene_sk
    assert result_data["coveragePart"] == "C"


def test_generate_coverage_part_d() -> None:
    sample_bene_sk = "405764107"
    result: Result = CliRunner().invoke(
        cli=main,
        args=[
            "--bene-sk",
            sample_bene_sk,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "all_coverage"),
            "--output-directory",
            "out-test",
            "--parts",
            "D",
        ],
    )

    assert result.exit_code == 0
    output_file: Path = Path("out-test/coverage-part-D.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["XREF_EFCTV_BENE_SK"] == sample_bene_sk
    assert result_data["coveragePart"] == "D"


def test_generate_coverage_part_dual() -> None:
    sample_bene_sk = "405764107"
    result: Result = CliRunner().invoke(
        cli=main,
        args=[
            "--bene-sk",
            sample_bene_sk,
            "--source-directory",
            str(SOURCE_DIR_SAMPLES_PATH / "all_coverage"),
            "--output-directory",
            "out-test",
            "--parts",
            "DUAL",
        ],
    )

    assert result.exit_code == 0
    output_file: Path = Path("out-test/coverage-dual.json")
    assert output_file.exists(), f"Expected output file not found: {output_file}"

    with output_file.open("r", encoding="utf-8") as f:
        result_data = json.load(f)

    assert isinstance(result_data, dict)
    assert result_data["XREF_EFCTV_BENE_SK"] == sample_bene_sk
    assert result_data["coveragePart"] == "DUAL"
