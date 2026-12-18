import json
import sys
from pathlib import Path
from typing import cast

import pandas as pd

from model_common import columns as f
from model_common.synthetic_files import (
    SYNTHETIC_BENE_HSTRY,
    SYNTHETIC_BENE_MBI_ID,
    SYNTHETIC_PRAUC,
    SYNTHETIC_PRVDR_HSTRY,
)


# we should only really need this for prior auth, since PA doesn't have it.
def find_bene_sk(mbi_num: str, source_directory: str) -> str:
    bene_history_path = f"{source_directory}/{SYNTHETIC_BENE_HSTRY}.csv"
    if Path(bene_history_path).exists():
        df_bene = pd.read_csv(bene_history_path, dtype=str, keep_default_na=False)
        match = df_bene[df_bene[f.BENE_MBI_ID] == mbi_num]
        if not match.empty:
            return match.iloc[0].get(f.BENE_SK, "123456789")

    # Try mapping using BENE_MBI_ID table if history doesn't have it
    mbi_table_path = f"{source_directory}/{SYNTHETIC_BENE_MBI_ID}.csv"
    if Path(mbi_table_path).exists():
        df_mbi = pd.read_csv(mbi_table_path, dtype=str, keep_default_na=False)
        match = df_mbi[df_mbi[f.BENE_MBI_ID] == mbi_num]
        if not match.empty:
            return match.iloc[0].get(f.BENE_SK, "123456789")

    return "123456789"


def ensure_provider_history_exists(npis: set[str], source_directory: str) -> None:
    # TODO this is feels wrong and needs to be pathable.
    # Not sure what that looks like
    poc_path = "sample-data/PRVDR_HSTRY_POC.csv"
    synth_path = f"{source_directory}/{SYNTHETIC_PRVDR_HSTRY}.csv"
    if not Path(poc_path).exists() or not Path(synth_path).exists():
        return

    df_poc = pd.read_csv(poc_path, dtype=str, keep_default_na=False)
    existing_npis = set(df_poc[f.PRVDR_SK])
    missing_npis = {n for n in npis if n} - existing_npis
    if not missing_npis:
        return

    df_synth = pd.read_csv(synth_path, dtype=str, keep_default_na=False)
    matches = df_synth[df_synth[f.PRVDR_SK].isin(list(missing_npis))]
    if not matches.empty:
        new_rows = matches.loc[:, df_poc.columns.to_list()].drop_duplicates(subset=f.PRVDR_SK)
        pd.concat([df_poc, new_rows], ignore_index=True).to_csv(poc_path, index=False)


def run(utn: str, source_directory: str, output_directory: str) -> None:
    prauc_path = f"{source_directory}/{SYNTHETIC_PRAUC}.csv"
    if not Path(prauc_path).exists():
        print("Run the generator or this will not go well.")
        sys.exit(1)

    df_prauc = pd.read_csv(prauc_path, dtype=str, keep_default_na=False)

    # Find matches for the specified UTN
    utn_matches = df_prauc[df_prauc[f.UTN] == utn]
    if utn_matches.empty:
        print(f"Error: No records found for UTN: {utn}")
        sys.exit(1)

    # Extract target MBI from the first match
    target_mbi = utn_matches.iloc[0][f.MBI_NUM]

    # Filter all rows matching target_mbi and UTN
    matching_rows_df = cast(
        pd.DataFrame,
        df_prauc[(df_prauc[f.UTN] == utn) & (df_prauc[f.MBI_NUM] == target_mbi)],
    ).copy()

    # Sort matching rows by CURRENT_SEGMENT (cast to int to sort correctly)
    matching_rows_df[f.CURRENT_SEGMENT] = matching_rows_df[f.CURRENT_SEGMENT].astype(int)
    matching_rows_df = matching_rows_df.set_index(f.CURRENT_SEGMENT, drop=False).sort_index()

    # Collect provider NPIs and ensure they exist in sample-data/PRVDR_HSTRY_POC.csv
    npi_cols = [c for c in matching_rows_df.columns if "NPI" in c]
    npis = set(matching_rows_df[npi_cols].to_numpy().ravel())
    ensure_provider_history_exists(npis, source_directory=source_directory)

    # Get bene_sk
    bene_sk = find_bene_sk(target_mbi, source_directory=source_directory)

    # First row for header information
    first_row = matching_rows_df.iloc[0]

    billing_npi = str(first_row.get(f.NPI, "")).strip()

    prior_auth_items: list[dict[str, str]] = []
    # Build prior_auth_items list of dicts
    for _, row in matching_rows_df.iterrows():
        current_seg = str(row[f.CURRENT_SEGMENT])
        item = {
            f.CURRENT_SEGMENT: current_seg,
        }
        for field in [
            f.HCPCS_OR_CPT_OR_HIPPS,
            f.PRICE_MOD1,
            f.PRICE_MOD2,
            f.PLACE_OF_SERV,
            f.REV_CODE_1,
            f.PA_DT_ADDED,
            f.PA_DT_UPDATED,
            f.PA_DECISION,
            f.PA_REQ_SUB_DT,
            f.PA_REQ_REC_DT,
            f.PA_DECISION_DT,
            f.PA_DECISION_EXP_DT,
            f.SERVICE_CNTS,
            f.SVC_RENDER_ST,
            f.MR_COUNT_IND,
            f.MR_COUNT_ST_DT,
            f.MR_COUNT_END_DT,
            f.RRB_EXCL_IND,
        ]:
            val = str(row.get(field, "")).strip()
            if val:
                item[field] = val
        prior_auth_items.append(item)

    # Determine derivedOutcome based on segment decisions
    has_pending = any(
        str(row.get(f.PA_DECISION, "")).strip() == "P" for _, row in matching_rows_df.iterrows()
    )
    derived_outcome = "partial" if has_pending else "complete"

    # Now we build our actual sample data.
    output_json = {
        "resourceType": "ExplanationOfBenefit-PriorAuth",
        "id": f"pa-{utn.replace('-', '')}",
        "createdDate": str(first_row.get(f.PA_DT_UPDATED, "")).strip(),
        "derivedOutcome": derived_outcome,
        "beneficiarySk": bene_sk,
        f.CLM_TYPE: str(first_row.get(f.CLM_TYPE, "")).strip(),
        f.UTN: utn,
        f.ICN_DCN: str(first_row.get(f.ICN_DCN, "")).strip(),
        f.UTN_VALID_ST_DT: str(first_row.get(f.UTN_VALID_ST_DT, "")).strip(),
        f.UTN_VALID_EN_DT: str(first_row.get(f.UTN_VALID_EN_DT, "")).strip(),
        f.MAC_ID: str(first_row.get(f.MAC_ID, "")).strip(),
        f.TOB: str(first_row.get(f.TOB, "")).strip(),
        f.NPI: billing_npi,
        f.NAME: str(first_row.get(f.NAME, "")).strip(),
        f.CMS_CERT: str(first_row.get(f.CMS_CERT, "")).strip(),
        # Avoid futzing too much with augment_sample_resources
        f.PRVDR_BLG_PRVDR_NPI_NUM: billing_npi,
        f.PRVDR_ATNDG_PRVDR_NPI_NUM: str(first_row.get(f.ATT_PHY_NPI, "")).strip(),
        f.PRVDR_RFRG_PRVDR_NPI_NUM: str(first_row.get(f.ORDER_REFER_NPI, "")).strip(),
        f.PRVDR_RNDRNG_PRVDR_NPI_NUM: str(first_row.get(f.RENDER_NPI, "")).strip(),
        f.PRVDR_OPRTG_PRVDR_NPI_NUM: str(first_row.get(f.OPERATE_NPI, "")).strip(),
        f.CLM_BLG_PRVDR_OSCAR_NUM: str(first_row.get(f.CMS_CERT, "")).strip(),
        "priorAuthItem": prior_auth_items,
    }

    output_file = Path(f"{output_directory}/eob-prior-auth.json")
    output_file.parent.mkdir(parents=True, exist_ok=True)

    with output_file.open(mode="w", encoding="utf-8") as out_file:
        json.dump(output_json, out_file, indent=2)

    print(f"Successfully generated sample JSON: {output_file}")
