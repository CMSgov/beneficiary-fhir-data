import click

from .eob_generator import SampleGenerator


@click.command(name="eob")
@click.option(
    "--clm-uniq-id",
    type=str,
    required=True,
    help="Pass the claim unique ID.",
)
@click.option(
    "--source-directory",
    type=str,
    required=False,
    help="Pass the source directory containing the claim files.",
    default="out",
)
@click.option(
    "--output-directory",
    type=str,
    required=False,
    help="Pass the output directory for the result file.",
    default="sample-data",
)
def eob_main(clm_uniq_id: str, source_directory: str, output_directory: str) -> None:
    generator = SampleGenerator(source_directory, output_directory)
    generator.run(clm_uniq_id=clm_uniq_id)
