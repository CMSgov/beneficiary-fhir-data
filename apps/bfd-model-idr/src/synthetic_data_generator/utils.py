from pathlib import Path
from zipfile import Path as ZipPath


# Detect whether the code is running out of a normal directory (local development)
# or inside a zipped environment (Snowflake stored procedure)
def _find_root() -> Path | ZipPath:
    here = Path(__file__).resolve().parent
    for parent in here.parents:
        if parent.suffix == ".zip" and parent.is_file():
            inner = here.relative_to(parent).as_posix()
            return ZipPath(parent, "" if inner == "." else f"{inner}/")
    return here


ROOT = _find_root()

_bundled_labels = ROOT / "security_labels.yml"
SECURITY_LABELS_PATH: Path | ZipPath = (
    _bundled_labels
    if _bundled_labels.is_file()
    else Path(__file__).resolve().parents[3]
    / "bfd-server-ng/src/main/resources/security_labels.yml"
)

_bundled_sushi = ROOT / "sushi"
SUSHI_PATH: Path | ZipPath = (
    _bundled_sushi if _bundled_sushi.is_dir() else Path(__file__).resolve().parents[2] / "sushi"
)

_bundled_ansi_sgntr = ROOT / "SYNTHETIC_CLM_ANSI_SGNTR.csv"
SYNTHETIC_CLM_ANSI_SGNTR_PATH: Path | ZipPath = (
    _bundled_ansi_sgntr
    if _bundled_ansi_sgntr.is_file()
    else Path(__file__).resolve().parents[2] / "sample-data/SYNTHETIC_CLM_ANSI_SGNTR.csv"
)


def parse_input(input: str) -> list[str]:
    return [s for i in input.split(",") if (s := i.strip().upper())]
