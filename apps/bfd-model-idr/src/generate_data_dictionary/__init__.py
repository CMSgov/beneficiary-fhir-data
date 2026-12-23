def main() -> None:
    # generate_data_dictionary.py runs its generation logic at import time
    from . import generate_data_dictionary  # noqa: F401  # pyright: ignore[reportUnusedImport]


if __name__ == "__main__":
    main()
