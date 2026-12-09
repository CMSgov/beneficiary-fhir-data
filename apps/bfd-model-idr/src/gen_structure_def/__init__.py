import click

from gen_structure_def.gen_def import StructureDefinitionGenerator

EOB_YAML: str = "ExplanationOfBenefit.yaml"


@click.command
@click.option(
    "--source-yaml",
    type=str,
    required=True,
    help="Pass the source data dictionary yaml file.",
)
@click.option(
    "--differential-file",
    type=str,
    required=True,
    help="Pass the differential target file.",
)
@click.option(
    "--ig-file",
    type=str,
    required=True,
    help="Pass basis ig file.",
)
@click.option(
    "--profile",
    type=str,
    required=True,
    help="Data dictionary profile.",
)
@click.option(
    "--name",
    type=str,
    required=True,
    help="Name of the Profile.",
)
@click.option(
    "--title",
    type=str,
    required=True,
    help="Title of the Profile.",
)
@click.option(
    "--description",
    type=str,
    required=True,
    help="Description of the Profile.",
)
@click.option(
    "--version",
    type=str,
    required=True,
    help="Generated Profile Version.",
)
@click.option(
    "--resource-type",
    type=str,
    required=True,
    help="Resource Type of the Profile.",
)
@click.option(
    "--applies-to",
    type=str,
    required=True,
    multiple=True,
    help="Applies to from the dicitionay support file of the Profile.",
)
@click.option(
    "--sources",
    type=str,
    required=True,
    multiple=True,
    help="Sources from the dicitionay support file of the Profile.",
)
@click.option(
    "--url",
    type=str,
    required=True,
    help="New Profile URL.",
)
@click.option(
    "--id",
    type=str,
    required=True,
    help="New Profile ID.",
)
def main(
    source_yaml: str,
    differential_file: str,
    ig_file: str,
    profile: str,
    version: str,
    name: str,
    title: str,
    description: str,
    resource_type: str,
    applies_to: list[str],
    sources: list[str],
    url: str,
    id: str,
) -> None:
    generator: StructureDefinitionGenerator = StructureDefinitionGenerator(
        id=id,
        source_yaml=source_yaml,
        differential_file=differential_file,
        url=url,
        profile=profile,
        version=version,
        name=name,
        title=title,
        description=description,
        base_definition=ig_file,
        resource_type=resource_type,
        applies_to=applies_to,
        sources=sources,
    )
    generator.run()


if __name__ == "__main__":
    main()
