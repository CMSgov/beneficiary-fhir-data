from collections.abc import Callable
from enum import StrEnum, auto
from pathlib import Path
from typing import Any, Self

import click
from pydantic import BaseModel, model_validator

from synthetic_data_generator.load_synthetic_output import BeneSkMode

_BATCH_SIZE = 50_000


class GeneratePacDataMode(StrEnum):
    NO = auto()
    IF_NONE = auto()
    ALWAYS = auto()


class SnowflakeGeneratorOptions(BaseModel):
    overwrite: str | None = None
    batch_size: int = _BATCH_SIZE
    truncate: bool = False
    bene_sk_mode: BeneSkMode = BeneSkMode.BENE_HSTRY
    pac_gen: GeneratePacDataMode = GeneratePacDataMode.IF_NONE
    samhsa: bool = True
    max_claims: int = 5
    min_claims: int = 5
    exclude_empty: bool = True
    claims: bool = False
    patients: int = 0
    force_ztm: bool = False

    @model_validator(mode="after")
    def _validate_claim_bounds(self) -> Self:
        if self.min_claims > self.max_claims:
            raise ValueError(
                f"min claims value of {self.min_claims} is greater than"
                f"max claims value of {self.max_claims}"
            )
        return self


def ensure_directory_exists(
    ctx: click.Context,  # noqa: ARG001
    param: click.Parameter,  # noqa: ARG001
    out_dir: Path,
) -> Path:
    out_dir.mkdir(parents=True, exist_ok=True)
    return out_dir


def common_options(function: Callable[..., Any]) -> Callable[..., Any]:
    function = click.option(
        "--force-ztm",
        is_flag=True,
        default=False,
        help=(
            'Allow "zero-to-many" rows (e.g. BENE_ENTLMT, c/d data, etc.) for an existing '
            "patient to be generated. This will introduce new rows for patients that previously "
            "had none. Useful if not all tables for a patient have been generated yet."
        ),
    )(function)

    function = click.option(
        "--patients",
        type=int,
        default=0,
        show_default=True,
        help=(
            "Number of NEW patients to generate. Does not affect patients regenerated when "
            "truncate flag is set to False"
        ),
    )(function)

    function = click.option(
        "--claims",
        is_flag=True,
        default=False,
        show_default=True,
        help=(
            "Automatically generate claims after patient generation using the generated BENE_HSTRY"
        ),
    )(function)

    function = click.option(
        "--exclude-empty",
        is_flag=True,
        default=True,
        show_default=True,
        help=(
            "Treat empty column values as non-existent and allow the generator to generate"
            "new values"
        ),
    )(function)

    function = click.option(
        "--min-claims",
        envvar="MIN_CLAIMS",
        type=int,
        default=5,
        show_default=True,
        help="Minimum number of claims to generate per person",
    )(function)

    function = click.option(
        "--max-claims",
        envvar="MAX_CLAIMS",
        type=int,
        default=5,
        show_default=True,
        help="Maximum number of claims to generate per person",
    )(function)

    function = click.option(
        "--samhsa",
        envvar="ENABLE_SAMHSA",
        is_flag=True,
        default=True,
        show_default=True,
        help="Enables generation of SAMHSA-related data",
    )(function)

    function = click.option(
        "--pac-gen",
        envvar="PAC_GEN",
        type=click.Choice(GeneratePacDataMode, case_sensitive=False),
        default=GeneratePacDataMode.IF_NONE,
        show_default=True,
        help=(
            "Generate new partially-adjudicated claims data based on choice. 'no' will never "
            "generate pac data, 'if_none' will generate if the input claims data has no pac CLMs, "
            "and 'always' will force the generation always"
        ),
    )(function)

    function = click.option(
        "--bene-sk-mode",
        envvar="BENE_SK_MODE",
        type=click.Choice(BeneSkMode, case_sensitive=False),
        default=BeneSkMode.BENE_HSTRY,
        show_default=True,
        help=(
            "Sets the mode for which tables from which distinct BENE_SKs are read when generating "
            "claims. 'bene_hstry' indicates that BENE_SKs are only loaded from BENE_HSTRY, 'clm' "
            "indicates loading from only from CLM. 'both' indicates loading from both"
        ),
    )(function)

    function = click.option(
        "--truncate",
        is_flag=True,
        default=False,
        show_default=True,
        help="Truncate tables before reloading. Default is false",
    )(function)

    function = click.option(
        "--batch-size",
        type=int,
        default=_BATCH_SIZE,
        show_default=True,
        help="Batch size of claims to process",
    )(function)

    return click.option(
        "--overwrite",
        show_default=True,
        help=(
            "Overwrites fields when regenerating synthetic data. For Snowflake flow should be "
            "comma separated TABLE.FIELD entries e.g. CLM.CLM_PMT_AMT or SYNTHETIC_FILE_NAME.FIELD "
            "if CSV flow"
        ),
    )(function)
