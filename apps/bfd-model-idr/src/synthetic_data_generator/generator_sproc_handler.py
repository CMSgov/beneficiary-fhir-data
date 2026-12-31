import logging
import sys
import time
from pathlib import Path

from snowflake.snowpark import Session

# Needed to find generator files inside Snowflake's environment
current_file_dir = Path(__file__).resolve().parent
package_root_dir = current_file_dir.parent

for path in (str(current_file_dir), str(package_root_dir)):
    if path not in sys.path:
        sys.path.append(path)

from synthetic_data_generator.claims_generator import generate  # noqa: E402
from synthetic_data_generator.load_synthetic_output import SnowflakeWriter  # noqa: E402
from synthetic_data_generator.patient_generator import load_inputs  # noqa: E402
from synthetic_data_generator.shared_options import SnowflakeGeneratorOptions  # noqa: E402

logger = logging.getLogger(__name__)


def generate_synthetic_data(
    session: Session,
    raw_options: dict[str, str | int | bool | None],
) -> None:
    options = SnowflakeGeneratorOptions.model_validate(raw_options)
    perf_start = time.perf_counter()
    db = (session.get_current_database() or "").replace('"', "")
    schema = (session.get_current_schema() or "").replace('"', "")
    writer = SnowflakeWriter(session, db, schema, options.overwrite, options.truncate)

    # generate patient data
    load_inputs(
        patients=options.patients,
        force_ztm=options.force_ztm,
        exclude_empty=options.exclude_empty,
        bene_sk_mode=options.bene_sk_mode,
        batch_size=options.batch_size,
        truncate=options.truncate,
        writer=writer,
    )

    # generate claim data
    if options.claims:
        generate(
            min_claims=options.min_claims,
            max_claims=options.max_claims,
            samhsa=options.samhsa,
            pac_gen=options.pac_gen,
            bene_sk_mode=options.bene_sk_mode,
            writer=writer,
            truncate=options.truncate,
            batch_size=options.batch_size,
        )

    duration = time.perf_counter() - perf_start
    logger.info("%.3f seconds to run the procedure", duration)
