import difflib
from collections.abc import Generator, Iterator
from pathlib import Path

import pytest
from syrupy.assertion import AssertionResult, SnapshotAssertion
from syrupy.extensions.json import JSONSnapshotExtension
from syrupy.types import SerializedData
from testcontainers.community.postgres import PostgresContainer

PROJECT_ROOT: Path = Path(__file__).resolve().parent
ERROR_OUTPUT_DIR: Path = PROJECT_ROOT / "__snapshot_errors__"


# Handles binary to text formatting of the diff
class TextJSONSnapshotExtension(JSONSnapshotExtension):
    def diff_lines(
        self,
        serialized_data: SerializedData,
        snapshot_data: SerializedData,
    ) -> Iterator[str]:
        actual: str = (
            serialized_data.decode(encoding="utf-8", errors="replace")
            if isinstance(serialized_data, bytes)
            else str(serialized_data)
        )
        expected: str = (
            snapshot_data.decode(encoding="utf-8", errors="replace")
            if isinstance(snapshot_data, bytes)
            else str(snapshot_data)
        )
        return difflib.unified_diff(
            a=expected.splitlines(),
            b=actual.splitlines(),
            fromfile="snapshot",
            tofile="received",
            lineterm="",
        )


# verbose -vv is required to get the diff quality needed so hard coding
def pytest_configure(config: pytest.Config) -> None:
    if config.option.verbose < 2:
        config.option.verbose = 2


@pytest.fixture(scope="module")
def postgres_db() -> Generator[tuple[PostgresContainer, str]]:
    with PostgresContainer(image="postgres:16", driver="") as postgres:
        conninfo: str = postgres.get_connection_url()
        yield postgres, conninfo


@pytest.fixture
def db_snapshot(snapshot: SnapshotAssertion) -> SnapshotAssertion:
    return snapshot.use_extension(extension_class=TextJSONSnapshotExtension)


# extracts the snapshot name for syrupy
def get_snapshot_name(item: pytest.Item) -> str | None:
    if not isinstance(item, pytest.Function):
        return None

    snapshot: SnapshotAssertion | None = next(
        (v for v in item.funcargs.values() if isinstance(v, SnapshotAssertion)),
        None,
    )
    if snapshot is None:
        return None

    # Find the failed execution (or fall back to the last execution)
    failed_exec: AssertionResult | None = next(
        (ex for ex in snapshot.executions.values() if not ex.success),
        next(reversed(list(snapshot.executions.values())), None),
    )

    if failed_exec is not None:
        # Syrupy stores the passed `name=` on the execution or test_location
        for attr in ("name", "snapshot_name"):
            val = getattr(failed_exec, attr, None)
            if val and val != "snapshot":
                return str(val)

    # Fallback: dump execution attributes if Syrupy version uses a different field name
    if failed_exec is not None:
        return str(vars(failed_exec))

    return None


# This method has to be in the conftest.py for pytest to pick it up
# conf test details
# https://docs.pytest.org/en/stable/reference/fixtures.html#conftest-py-sharing-fixtures-across-multiple-files
@pytest.hookimpl(wrapper=True)
def pytest_runtest_makereport(
    item: pytest.Item,
    call: pytest.CallInfo[None],  # noqa: ARG001
) -> Generator[None, pytest.TestReport, pytest.TestReport]:
    report: pytest.TestReport = yield

    if report.when == "call" and report.failed:
        snap_name: str | None = get_snapshot_name(item)
        file_name: str = "snaptest_error"
        if snap_name:
            file_name = f"{snap_name}_errors"
        ERROR_OUTPUT_DIR.mkdir(exist_ok=True)
        error_file: Path = ERROR_OUTPUT_DIR / f"{file_name}.txt"
        lines: list[str] = []
        if snap_name:
            lines.append(snap_name)
        # extracts only the lines that have the diff from the report
        lines.extend([line for line in report.longreprtext.splitlines() if line.startswith("E")])
        error_file.write_text(data="\n".join(lines), encoding="utf-8")

    return report
