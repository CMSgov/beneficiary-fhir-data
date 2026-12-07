from pathlib import Path

import requests
from requests.models import Response

from gen_structure_def.gen_def import StructureDefinitionGenerator


def download_structure_definition(narrative_url: str, output_path: Path) -> None:
    """Convert an IG narrative page URL into its raw JSON canonical form and download it."""
    json_url: str = narrative_url.replace("/en/", "/") + ".json"
    resp: Response = requests.get(url=json_url, headers={"Accept": "application/fhir+json"})
    resp.raise_for_status()
    output_path.write_text(data=resp.text, encoding="utf-8")
    print(f"Downloaded: {json_url} -> {output_path}")


def test_pharmacy_successfully() -> None:
    base_url: str = "https://hl7.org/fhir/us/carin-bb/STU2.2/en/StructureDefinition-C4BB-ExplanationOfBenefit-Pharmacy"
    test_dir: Path = (
        Path(__file__).resolve().parent.parent.parent / "structure-definition/generation"
    )
    yaml_path: Path = (
        Path(__file__).resolve().parent.parent.parent
        / "dictionary-support-files/ExplanationOfBenefit-Pharmacy.yaml"
    )
    ig_file: Path = test_dir / "phar-ig.json"
    diff_file: Path = test_dir / "phar-diff.json"
    download_structure_definition(narrative_url=base_url, output_path=ig_file)
    generator: StructureDefinitionGenerator = StructureDefinitionGenerator(
        source_yaml=str(yaml_path),
        differential_file=str(diff_file),
        url="https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Pharmacy",
        profile="CMS",
        version="2.2.0",
        name="ExplanationOfBenefit-Pharmacy-CMS",
        title="ExplanationOfBenefit Pharmacy CMS",
        description="This is the CMS Pharmacy Profile.",
        base_definition=str(ig_file),
        resource_type="ExplanationOfBenefit",
        applies_to=["Pharmacy"],
        sources=["DDPS"],
    )
    generator.run()
    ig_file.unlink(missing_ok=True)
    diff_file.unlink(missing_ok=True)


def test_inpatient_successfully() -> None:
    base_url: str = "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Inpatient-Institutional"
    test_dir: Path = (
        Path(__file__).resolve().parent.parent.parent / "structure-definition/generation"
    )
    yaml_path: Path = (
        Path(__file__).resolve().parent.parent.parent
        / "dictionary-support-files/ExplanationOfBenefit.yaml"
    )
    ig_file: Path = test_dir / "ip-ig.json"
    diff_file: Path = test_dir / "ip-diff.json"
    download_structure_definition(narrative_url=base_url, output_path=ig_file)
    generator: StructureDefinitionGenerator = StructureDefinitionGenerator(
        source_yaml=str(yaml_path),
        differential_file=str(diff_file),
        url="https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Inpatient-Institutional",
        profile="CMS",
        version="2.2.0",
        name="ExplanationOfBenefit-Inpatient-CMS",
        title="ExplanationOfBenefit Inpatient CMS",
        description="This is the CMS Inpatient Profile.",
        base_definition=str(ig_file),
        resource_type="ExplanationOfBenefit",
        applies_to=["Inpatient"],
        sources=["NCH", "FISS"],
    )
    generator.run()
    ig_file.unlink(missing_ok=True)
    diff_file.unlink(missing_ok=True)


def test_outpatient_successfully() -> None:
    base_url: str = "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Inpatient-Institutional"
    test_dir: Path = (
        Path(__file__).resolve().parent.parent.parent / "structure-definition/generation"
    )
    yaml_path: Path = (
        Path(__file__).resolve().parent.parent.parent
        / "dictionary-support-files/ExplanationOfBenefit.yaml"
    )
    ig_file: Path = test_dir / "op-ig.json"
    diff_file: Path = test_dir / "op-diff.json"
    download_structure_definition(narrative_url=base_url, output_path=ig_file)
    generator: StructureDefinitionGenerator = StructureDefinitionGenerator(
        source_yaml=str(yaml_path),
        differential_file=str(diff_file),
        url="https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Outpatient-Institutional",
        profile="CMS",
        version="2.2.0",
        name="ExplanationOfBenefit-Outpatient-CMS",
        title="ExplanationOfBenefit Outpatient CMS",
        description="This is the CMS Outpatient Profile.",
        base_definition=str(ig_file),
        resource_type="ExplanationOfBenefit",
        applies_to=["Outpatient"],
        sources=["NCH", "FISS"],
    )
    generator.run()
    ig_file.unlink(missing_ok=True)
    diff_file.unlink(missing_ok=True)


def test_outpatient_non_clinician_successfully() -> None:
    base_url: str = "https://build.fhir.org/ig/HL7/carin-bb/en/StructureDefinition-C4BB-ExplanationOfBenefit-Professional-NonClinician"
    test_dir: Path = (
        Path(__file__).resolve().parent.parent.parent / "structure-definition/generation"
    )
    yaml_path: Path = (
        Path(__file__).resolve().parent.parent.parent
        / "dictionary-support-files/ExplanationOfBenefit.yaml"
    )
    ig_file: Path = test_dir / "op-ig.json"
    diff_file: Path = test_dir / "op-diff.json"
    download_structure_definition(narrative_url=base_url, output_path=ig_file)
    generator: StructureDefinitionGenerator = StructureDefinitionGenerator(
        source_yaml=str(yaml_path),
        differential_file=str(diff_file),
        url="https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Professional-NonClinician",
        profile="CMS",
        version="2.2.0",
        name="ExplanationOfBenefit-Professional-NonClinician-CMS",
        title="ExplanationOfBenefit Professional NonClinician CMS",
        description="This is the CMS Professional NonClinician Profile.",
        base_definition=str(ig_file),
        resource_type="ExplanationOfBenefit",
        applies_to=["Carrier", "DME"],
        sources=["NCH", "MCS", "VMS"],
    )
    generator.run()
    ig_file.unlink(missing_ok=True)
    diff_file.unlink(missing_ok=True)
