import argparse
import http
import json
import logging
import tarfile
import time
from collections import defaultdict
from pathlib import Path
from typing import Any

import requests

logging.basicConfig(level=logging.INFO, format="%(levelname)s: %(message)s")
logger = logging.getLogger(__name__)


def download_package(
    package_id: str, version: str, download_dir: Path, session: requests.Session
) -> Path:
    """Download pkg if not local."""
    download_dir.mkdir(exist_ok=True)
    package_path = download_dir / f"{package_id}-{version}.tgz"

    if package_path.exists():
        return package_path

    url = f"https://packages.fhir.org/{package_id}/{version}"
    logger.info("Downloading %s", package_id)

    response = session.get(url, timeout=30)
    response.raise_for_status()
    with package_path.open("wb") as f:
        f.write(response.content)
    return package_path


def parse_manifest(manifest_file: str) -> dict[str, list[str]]:
    """Parse manifest."""
    path = Path(manifest_file)
    if not path.exists():
        logger.error("Manifest %s not found.", manifest_file)
        return {}

    package_map: defaultdict[str, list[str]] = defaultdict(list)
    current_package = None

    with path.open() as f:
        for raw_line in f:
            line = raw_line.strip()
            if not line or line.startswith("#"):
                continue
            if line.startswith("[") and line.endswith("]"):
                current_package = line[1:-1]
            elif current_package:
                package_map[current_package].append(line)
    return package_map


def upload_resource(
    base_url: str, resource_json: dict[str, Any], session: requests.Session
) -> None:
    """Upload resource to Matchbox."""
    rtype = resource_json.get("resourceType")
    rid = resource_json.get("id")
    if not rtype or not rid:
        return

    url = f"{base_url}/{rtype}/{rid}"
    try:
        resp = session.put(
            url,
            json=resource_json,
            headers={"Content-Type": "application/fhir+json"},
            timeout=60,
        )
        if resp.status_code in [http.HTTPStatus.OK, http.HTTPStatus.CREATED]:
            logger.info("Uploaded %s/%s", rtype, rid)
        else:
            logger.error("Failed %s/%s: %s", rtype, rid, resp.status_code)
    except Exception as e:
        logger.error("Error uploading %s: %s", rid, e)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://localhost:18080/matchboxv3/fhir")
    parser.add_argument(
        "--manifest",
        default=str(Path(__file__).resolve().parent / "matchbox_profiles.txt"),
    )
    args = parser.parse_args()

    # This replicates the healthcheck in the docker compose because podman doesn't like healthchecks
    # This also assumes it will eventually work, and also assumes it is being run from inside the
    # container and targeting the local matchbox server.
    logger.info("Waiting for local matchbox server to start...")
    num_tries = 30
    for i in range(30):
        try:
            if requests.get("http://matchbox:8080/matchboxv3/actuator/health", timeout=5).ok:
                break
        except requests.RequestException as ex:
            if i == num_tries - 1:
                raise ex
        time.sleep(5)

    session = requests.Session()
    package_map = parse_manifest(args.manifest)
    download_dir = Path("temp_packages")

    for pkg_info, resources in package_map.items():
        if "#" not in pkg_info:
            continue

        pkg_id, version = pkg_info.split("#")
        try:
            pkg_path = download_package(pkg_id, version, download_dir, session)
            logger.info("Processing %s", pkg_info)

            resource_set = set(resources)
            with tarfile.open(pkg_path, "r:gz") as tar:
                for member in tar.getmembers():
                    if member.name.endswith(".json"):
                        fname = Path(member.name).name.replace(".json", "")
                        if fname in resource_set:
                            extracted = tar.extractfile(member)
                            if extracted is None:
                                continue
                            content = json.loads(extracted.read())
                            upload_resource(args.url, content, session)
                            resource_set.remove(fname)

            for missing in resource_set:
                logger.warning("Not found in package: %s", missing)

        except Exception as e:
            logger.error("Error processing %s: %s", pkg_info, e)


if __name__ == "__main__":
    main()
