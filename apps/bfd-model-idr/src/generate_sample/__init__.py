import click

from .beneficiary import beneficiary_main
from .coverage import coverage_main
from .eob import eob_main
from .prior_auth import prior_auth_main


@click.group()
def main() -> None:
    """Generate sample FHIR Resources files."""


main.add_command(beneficiary_main)
main.add_command(coverage_main)
main.add_command(eob_main)
main.add_command(prior_auth_main)

if __name__ == "__main__":
    main()
