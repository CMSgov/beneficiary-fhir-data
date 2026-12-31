# Model Common

The files in this directory are intended to be the source of truth of shared constants between `bfd-model-common` and `bfd-model-idr` like claim type codes, column names, and synthetic file names.

The files are:

* `claim_type_codes`: Contains all claim type codes constants used for synthetic data generator and for partitioning claims when loading data into BFD.
* `columns`: Contains all column names used for synthetic data generation in `synthetic_data_generator` and for sample generation in `generate_sample`
* `synthetic_files`: Contains all synthetic file names also used for synthetic data generation in `synthetic_data_generator` and for sample generation in `generate_sample`
