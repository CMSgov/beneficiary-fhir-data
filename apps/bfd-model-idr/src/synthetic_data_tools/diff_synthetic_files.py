import csv
import subprocess
import sys
from pathlib import Path
from typing import Any

import click
from daff import (  # pyright: ignore[reportMissingTypeStubs]
    Alignment,
    CompareFlags,
    CompareTable,
    Coopy,
    PythonTableView,
    TableDiff,
    TerminalDiffRender,
)

from synthetic_data_generator.schema_utils import (
    TableSchema,
    fetch_schemas,
    get_table_name_from_file_name,
)


def _load_csv_to_daff(file_path: Path) -> PythonTableView:
    with file_path.open(newline="", encoding="utf-8") as f:
        reader = csv.reader(f)
        data: list[list[str]] = list(reader)
    return PythonTableView(data)


def _compare_tables(
    local: PythonTableView, remote: PythonTableView, flags: CompareFlags
) -> CompareTable:
    return Coopy.compareTables(local, remote, flags)  # pyright: ignore[reportUnknownMemberType]


def _diff_csv_files(
    original_file: Path,
    regenerated_file: Path,
    primary_keys_per_table: dict[str, list[Any]],
    show_entire_diff: bool = False,
) -> bool:
    """Compare two CSV files with daff, print the result, and return True if they differ."""
    file_name: str = original_file.name
    original_table: PythonTableView = _load_csv_to_daff(original_file)
    regen_table: PythonTableView = _load_csv_to_daff(regenerated_file)

    flags: CompareFlags = CompareFlags()
    # Show all columns so we can display pks even though they're unchanged.
    # This makes the rows with changes easier to identify to debug.
    flags.unchanged_column_context = 999
    table_name = get_table_name_from_file_name(file_name.removesuffix(".csv"))
    pks = primary_keys_per_table.get(table_name, [])
    if pks:
        flags.ids = pks

    compare_tables: CompareTable = _compare_tables(original_table, regen_table, flags)
    alignment: Alignment = compare_tables.align()
    diff: list[Any] = []
    table_diff: PythonTableView = PythonTableView(diff)
    highlighter: TableDiff = TableDiff(alignment, flags)
    highlighter.hilite(table_diff)  # pyright: ignore[reportUnknownMemberType]

    if not highlighter.hasDifference():
        print(f"MATCH: {file_name}")
        return False

    print(f"MISMATCH: {file_name}")

    print("--- Sample of Changes Detected ---")
    if len(diff) > 1:
        header_idx = 0
        column_schema_changes_row = None
        # if a column gets added or deleted daff marks the action ! for diff[0] and
        # diff[1] will contain @@ and the column names. If no column name is added then
        # diff[0] will contain @@ and the column names
        for row_idx, row in enumerate(diff):
            if row[0] == "!":
                column_schema_changes_row = row
            elif row[0] == "@@":
                header_idx = row_idx
                break

        if column_schema_changes_row is not None:
            added_cols = [
                diff[header_idx][column_idx]
                for column_idx, action in enumerate(column_schema_changes_row)
                if column_idx > 0 and action == "+++"
            ]
            removed_cols = [
                diff[header_idx][column_idx]
                for column_idx, action in enumerate(column_schema_changes_row)
                if column_idx > 0 and action == "---"
            ]
            if added_cols:
                print(f"! Added columns: {', '.join(added_cols)}")
            if removed_cols:
                print(f"! Removed columns: {', '.join(removed_cols)}")

        data_rows: list[Any] = diff[header_idx + 1 :]
        # column 0 is the action column that shows symbols like -> (modified),
        # ++ (added), or --- (deleted)
        keep_columns: list[int] = [0]
        sample_changed_rows: list[Any] = []
        modified_rows_seen: set[Any] = set()

        # if there are any modified cells get the field names, actual values, and pks
        # to identify the row
        for column_idx in range(1, len(diff[header_idx])):
            column_name = diff[header_idx][column_idx]
            is_pk: bool = column_name in pks

            modified_row_idx = None
            for row_idx, row in enumerate(data_rows):
                if row[0] == "->" and "->" in row[column_idx]:
                    modified_row_idx = row_idx
                    break

            if modified_row_idx is not None or is_pk:
                keep_columns.append(column_idx)
                # more than one column value can be modified so we don't want to print
                # the same row more than once
                if modified_row_idx is not None and modified_row_idx not in modified_rows_seen:
                    modified_rows_seen.add(modified_row_idx)
                    # We'll only show one example per field that has had its value
                    # modified instead of showing 1k+ rows for the same modified field
                    sample_changed_rows.append(data_rows[modified_row_idx])

        # If there are row inserts and/or deletes for the file, grab one example
        # insert (+++) and/or one example delete (---). Only show the pks of the row
        # to identify the row
        for action in ("+++", "---"):
            for row_idx, row in enumerate(data_rows):
                if row[0] == action:
                    modified_rows_seen.add(row_idx)
                    sample_changed_rows.append(row)
                    if not show_entire_diff:
                        break

        rows_to_render: list[Any] = [diff[header_idx], *sample_changed_rows]
        # if a table does not have pks then default to showing all columns
        if len(keep_columns) == 1:
            keep_columns = list(range(len(diff[header_idx])))
        granular_diff: list[list[Any]] = [
            [row[column_idx] for column_idx in keep_columns] for row in rows_to_render
        ]
        table_diff = PythonTableView(granular_diff)

    renderer: TerminalDiffRender = TerminalDiffRender()
    print(renderer.render(table_diff))  # pyright: ignore[reportUnknownMemberType]
    print("----------------------------------")
    return True


def _fetch_primary_keys() -> dict[str, list[Any]]:
    schemas: dict[str, TableSchema] = fetch_schemas()
    return {table: list(schema.primary_keys) for table, schema in schemas.items()}


def _fetch_primary_keys_or_empty() -> dict[str, list[Any]]:
    try:
        return _fetch_primary_keys()
    except Exception as e:
        print(f"Note: could not fetch table primary keys ({e}); comparing without them.")
        return {}


# check a local synthetic file against its version on target_branch with daff
def _compare_with_branch(source: Path, target_branch: str) -> None:
    branch_file = Path("/tmp") / source.name
    result = subprocess.run(
        ["git", "show", f"{target_branch}:./{source.name}"],
        cwd=source.resolve().parent,
        capture_output=True,
        check=False,
    )
    if result.returncode != 0:
        print(
            f"Error: unable to read '{source}' from {target_branch}: "
            + result.stderr.decode(errors="replace").strip()
        )
        sys.exit(1)
    branch_file.write_bytes(result.stdout)

    print(f"Comparing {target_branch} ('{branch_file}') vs '{source}'")
    print("==================================================")

    if _diff_csv_files(branch_file, source, _fetch_primary_keys_or_empty(), show_entire_diff=True):
        sys.exit(1)


# compare two local synthetic files with daff
def _compare_files(source: Path, target: Path) -> None:
    print(f"Comparing '{source}' vs '{target}'")
    print("==================================================")

    if _diff_csv_files(source, target, _fetch_primary_keys_or_empty(), show_entire_diff=True):
        sys.exit(1)


# perform src vs target directory table vs table diffs with daff
def _compare_directories(src_dir: Path, regen_dir: Path) -> None:
    for directory in (src_dir, regen_dir):
        if not Path.iterdir(directory):
            print(f"Error: Directory '{directory}' does not exist.")
            sys.exit(1)

    print(f"Comparing CSV files in '{src_dir}' vs '{regen_dir}'")
    print("==================================================")

    mismatch_count = 0
    original_csv_files = [
        file
        for file in src_dir.iterdir()
        if file.suffix == ".csv" and file.name.startswith("SYNTHETIC")
    ]

    if len(original_csv_files) == 0:
        print("Source directory does not contain any synthetic CSV files")

    primary_keys_per_table = _fetch_primary_keys()

    for file in original_csv_files:
        file_name: str = file.name
        original_file: Path = src_dir / file_name
        regenerated_file: Path = regen_dir / file_name

        if Path.is_file(regenerated_file):
            if _diff_csv_files(original_file, regenerated_file, primary_keys_per_table):
                mismatch_count += 1
        else:
            print(f"'{file_name}' exists in {src_dir.name} but is missing in {regen_dir.name}")
            mismatch_count += 1

    print("==================================================")
    if mismatch_count > 0:
        print(
            f"{mismatch_count} file(s) do not have matching data content post regeneration. "
            + "Verify if this is intended."
        )
        sys.exit(1)
    else:
        print("Files are identical post regeneration. Verify if this is intended.")


@click.command()
@click.argument(
    "source",
    type=click.Path(exists=True, path_type=Path),
)
@click.argument(
    "target",
    required=False,
    type=click.Path(exists=True, path_type=Path),
)
@click.option(
    "--target-branch",
    help="Git branch to compare a single SOURCE file against, e.g. origin/master.",
)
def main(source: Path, target: Path | None, target_branch: str | None) -> None:
    # --target-branch: diff the SOURCE file against its version on that branch
    if target_branch is not None:
        if target is not None:
            raise click.UsageError("--target-branch cannot be combined with TARGET.")
        if not source.is_file():
            raise click.UsageError("--target-branch only works with a single SOURCE file.")
        _compare_with_branch(source, target_branch)
        return
    # target omitted, only source file specified
    if target is None:
        if source.is_file():
            _compare_with_branch(source, target_branch="origin/master")
        else:
            msg: str = "Provide SOURCE file, not directory, for comparison against origin/master"
            raise click.UsageError(message=msg)
    # otherwise: local SOURCE vs TARGET, both files or both directories
    else:
        if source.is_file() and target.is_file():
            _compare_files(source, target)
        elif source.is_dir() and target.is_dir():
            _compare_directories(source, target)
        else:
            raise click.UsageError("""When specifying both: SOURCE and TARGET must both be files
            or both be directories.""")


if __name__ == "__main__":
    main()
