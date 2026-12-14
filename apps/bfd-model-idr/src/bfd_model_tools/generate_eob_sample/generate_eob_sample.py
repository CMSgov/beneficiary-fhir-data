import json
import sys
from pathlib import Path
from typing import Any

from idr_common import columns as f
from idr_common.claim_type_codes import (
    ADJUDICATED_PROFESSIONAL_CARRIER_NCH_CDS,
    ADJUDICATED_PROFESSIONAL_DME_NCH_CDS,
    ADJUDICATED_PROFESSIONAL_NCH_CDS,
    FISS_SS_CDS,
    INSTITUTIONAL_CDS,
    INSTITUTIONAL_HHA_NCH_CD,
    INSTITUTIONAL_HOSPICE_ELECTION_CDS,
    INSTITUTIONAL_HOSPICE_NCH_CD,
    INSTITUTIONAL_INPATIENT_NCH_CD,
    INSTITUTIONAL_MA_NCH_CDS,
    INSTITUTIONAL_OUTPATIENT_NCH_CD,
    INSTITUTIONAL_SNF_NCH_CDS,
    MCS_SS_CDS,
    PHARMACY_CDS,
    VMS_SS_CDS,
)
from idr_common.synthetic_files import (
    SYNTHETIC_CLM,
    SYNTHETIC_CLM_DCMTN,
    SYNTHETIC_CLM_DT_SGNTR,
    SYNTHETIC_CLM_INSTNL,
    SYNTHETIC_CLM_LCTN_HSTRY,
    SYNTHETIC_CLM_LINE_FISS,
    SYNTHETIC_CLM_LINE_INSTNL,
    SYNTHETIC_CLM_LINE_MCS,
    SYNTHETIC_CLM_LINE_PRFNL,
    SYNTHETIC_CLM_LINE_RX,
    SYNTHETIC_CLM_PRFNL,
    SYNTHETIC_CLM_PROD,
    SYNTHETIC_CLM_VAL,
    SYNTHETIC_CNTRCT_PBP_NUM,
    SYNTHETIC_PRVDR_HSTRY,
)

from .clm_line import ClmLineBuilder
from .param import Param
from .util import (
    extract_col_str,
    read_multi_line_file,
    read_single_line_file,
    sample_name_for_claim_type,
)

CLM_COL = [
    f.CLM_FINL_ACTN_IND,
    f.BENE_SK,
    f.CLM_TYPE_CD,
    f.CLM_UNIQ_ID,
    f.CLM_CNTL_NUM,
    f.CLM_FROM_DT,
    f.CLM_THRU_DT,
    f.CLM_EFCTV_DT,
    f.CLM_SRC_ID,
    f.META_SRC_SK,
    f.PRVDR_BLG_PRVDR_NPI_NUM,
    f.CLM_ORIG_CNTL_NUM,
    f.CLM_SRVC_PRVDR_GNRC_ID_NUM,
    f.CLM_PD_DT,
    f.CLM_PRSBNG_PRVDR_GNRC_ID_NUM,
    f.PRVDR_PRSBNG_ID_QLFYR_CD,
    f.CLM_BENE_PMT_AMT,
    f.CLM_OTHR_TP_PD_AMT,
    f.PRVDR_SRVC_ID_QLFYR_CD,
    f.CLM_MDCR_DDCTBL_AMT,
    f.CLM_PMT_AMT,
    f.CLM_PRVDR_PMT_AMT,
    f.CLM_SBMT_CHRG_AMT,
    f.CLM_MDCR_COINSRNC_AMT,
    f.CLM_NCVRD_CHRG_AMT,
    f.CLM_BLOOD_LBLTY_AMT,
    f.CLM_BLG_PRVDR_OSCAR_NUM,
    f.CLM_RFRG_PRVDR_PIN_NUM,
    f.CLM_ALOWD_CHRG_AMT,
    f.CLM_BENE_PMT_COINSRNC_AMT,
    f.PRVDR_RNDRNG_PRVDR_NPI_NUM,
    f.CLM_BILL_FAC_TYPE_CD,
    f.CLM_BILL_CLSFCTN_CD,
    f.CLM_BILL_FREQ_CD,
    f.CLM_BLOOD_PT_FRNSH_QTY,
    f.CLM_NCH_PRMRY_PYR_CD,
    f.CLM_QUERY_CD,
    f.CLM_IDR_LD_DT,
    f.CLM_CNTRCTR_NUM,
    f.CLM_ADJSTMT_TYPE_CD,
    f.CLM_DISP_CD,
    f.CLM_PRVDR_RMNG_DUE_AMT,
    f.CLM_BLG_PRVDR_ZIP5_CD,
    f.GEO_BLG_SSA_STATE_CD,
    f.CLM_BLG_PRVDR_TAX_NUM,
    f.PRVDR_ATNDG_PRVDR_NPI_NUM,
    f.PRVDR_OPRTG_PRVDR_NPI_NUM,
    f.PRVDR_OTHR_PRVDR_NPI_NUM,
    f.CLM_OTHR_PRVDR_NPI_NUM,
    f.CLM_RNDRG_PRVDR_NPI_NUM,
    f.CLM_BLOOD_CHRG_AMT,
    f.CLM_BLOOD_NCVRD_CHRG_AMT,
    f.CLM_COB_PTNT_RESP_AMT,
    f.CLM_PRVDR_INTRST_PD_AMT,
    f.CLM_PRVDR_OTAF_AMT,
    f.CLM_BNFT_ENHNCMT_1_CD,
    f.CLM_BNFT_ENHNCMT_2_CD,
    f.CLM_BNFT_ENHNCMT_3_CD,
    f.CLM_BNFT_ENHNCMT_4_CD,
    f.CLM_BNFT_ENHNCMT_5_CD,
    f.CLM_ACO_CARE_MGMT_HCBS_SW,
    f.CLM_TOT_CNTRCTL_AMT,
    f.CLM_ATNDG_FED_PRVDR_SPCLTY_CD,
    f.CLM_RLT_COND_SGNTR_SK,
    f.CLM_SBMT_FRMT_CD,
    f.CLM_SBMTR_CNTRCT_NUM,
    f.CLM_SBMTR_CNTRCT_PBP_NUM,
    f.CLM_DT_SGNTR_SK,
    f.CLM_PD_STUS_CD,
    f.CLM_RIC_CD,
    f.CLM_BENE_PD_AMT,
]

PROV_COL = [f.PRVDR_LAST_NAME]

DIAG_COL = [
    f.CLM_VAL_SQNC_NUM,
    f.CLM_DGNS_CD,
    f.CLM_DGNS_PRCDR_ICD_IND,
    f.CLM_PROD_TYPE_CD,
    f.CLM_POA_IND,
]

PROF_COMP_COL = [
    f.CLM_PRVDR_ACNT_RCVBL_OFST_AMT,
    f.CLM_MDCR_PRFNL_PRMRY_PYR_AMT,
    f.CLM_AUDT_TRL_STUS_CD,
    f.CLM_CARR_PMT_DNL_CD,
    f.CLM_MDCR_PRFNL_PRVDR_ASGNMT_SW,
    f.CLM_CLNCL_TRIL_NUM,
]

SIG_LINE_COL = [
    f.CLM_SUBMSN_DT,
    f.CLM_NCH_WKLY_PROC_DT,
    f.CLM_CMS_PROC_DT,
    f.CLM_ACTV_CARE_FROM_DT,
    f.CLM_DSCHRG_DT,
    f.CLM_MDCR_EXHSTD_DT,
    f.CLM_NCVRD_FROM_DT,
    f.CLM_NCVRD_THRU_DT,
    f.CLM_ACTV_CARE_THRU_DT,
    f.CLM_QLFY_STAY_FROM_DT,
    f.CLM_QLFY_STAY_THRU_DT,
    f.CLM_DT_SGNTR_SK,
]

DCSTN_COL = [
    f.CLM_NRLN_RIC_CD,
]

LCTN_COL = [f.CLM_AUDT_TRL_STUS_CD]

CTN_PBP_COL = [f.CNTRCT_PBP_NAME]

INST_COL = [
    f.CLM_MDCR_HHA_TOT_VISIT_CNT,
    f.CLM_MDCR_HOSPC_PRD_CNT,
    f.CLM_MDCR_INSTNL_PRMRY_PYR_AMT,
    f.CLM_MDCR_IP_LRD_USE_CNT,
    f.CLM_INSTNL_PER_DIEM_AMT,
    f.CLM_INSTNL_CVRD_DAY_CNT,
    f.CLM_HIPPS_UNCOMPD_CARE_AMT,
    f.CLM_MDCR_IP_PPS_DSPRPRTNT_AMT,
    f.CLM_MDCR_IP_PPS_DRG_WT_NUM,
    f.CLM_INSTNL_MDCR_COINS_DAY_CNT,
    f.CLM_INSTNL_NCVRD_DAY_CNT,
    f.CLM_MDCR_IP_PPS_EXCPTN_AMT,
    f.CLM_MDCR_IP_PPS_CPTL_FSP_AMT,
    f.CLM_MDCR_IP_PPS_CPTL_IME_AMT,
    f.CLM_MDCR_IP_PPS_OUTLIER_AMT,
    f.CLM_MDCR_IP_PPS_CPTL_HRMLS_AMT,
    f.CLM_MDCR_IP_PPS_CPTL_TOT_AMT,
    f.CLM_INSTNL_DRG_OUTLIER_AMT,
    f.CLM_INSTNL_PRFNL_AMT,
    f.CLM_FINL_STDZD_PYMT_AMT,
    f.CLM_HAC_RDCTN_PYMT_AMT,
    f.CLM_HIPPS_MODEL_BNDLD_PMT_AMT,
    f.CLM_HIPPS_READMSN_RDCTN_AMT,
    f.CLM_HIPPS_VBP_AMT,
    f.CLM_MDCR_IP_1ST_YR_RATE_AMT,
    f.CLM_MDCR_IP_SCND_YR_RATE_AMT,
    f.CLM_PPS_MD_WVR_STDZD_VAL_AMT,
    f.CLM_SITE_NTRL_CST_BSD_PYMT_AMT,
    f.CLM_SITE_NTRL_IP_PPS_PYMT_AMT,
    f.CLM_SS_OUTLIER_STD_PYMT_AMT,
    f.DGNS_DRG_CD,
    f.CLM_ADMSN_TYPE_CD,
    f.BENE_PTNT_STUS_CD,
    f.CLM_MDCR_INSTNL_MCO_PD_SW,
    f.CLM_ADMSN_SRC_CD,
    f.CLM_PPS_IND_CD,
    f.CLM_HHA_LUP_IND_CD,
    f.CLM_HHA_RFRL_CD,
    f.DGNS_DRG_OUTLIER_CD,
    f.CLM_MDCR_NPMT_RSN_CD,
    f.CLM_FI_ACTN_CD,
    f.CLM_MDCR_IP_BENE_DDCTBL_AMT,
    f.CLM_OP_SRVC_TYPE_CD,
    f.CLM_MDCR_INSTNL_BENE_PD_AMT,
    f.CLM_INSTNL_LOW_VOL_PMT_AMT,
]

CLM_VAL_COL = [
    f.CLM_VAL_CD,
    f.CLM_VAL_AMT,
]

PROC_COL = [
    f.CLM_VAL_SQNC_NUM,
    f.CLM_PRCDR_PRFRM_DT,
    f.CLM_PRCDR_CD,
    f.CLM_DGNS_PRCDR_ICD_IND,
]

RX_LINE_COL = [
    f.CLM_LINE_GRS_ABOVE_THRSHLD_AMT,
    f.CLM_LINE_GRS_BLW_THRSHLD_AMT,
    f.CLM_LINE_LIS_AMT,
    f.CLM_LINE_PLRO_AMT,
    f.CLM_RPTD_MFTR_DSCNT_AMT,
    f.CLM_LINE_INGRDNT_CST_AMT,
    f.CLM_LINE_SRVC_CST_AMT,
    f.CLM_LINE_SLS_TAX_AMT,
    f.CLM_LINE_VCCN_ADMIN_FEE_AMT,
    f.CLM_PRCNG_EXCPTN_CD,
    f.CLM_LINE_RPTD_GAP_DSCNT_AMT,
    f.CLM_LINE_AUTHRZD_FILL_NUM,
    f.CLM_PHRMCY_SRVC_TYPE_CD,
    f.CLM_LINE_RX_ORGN_CD,
    f.CLM_BRND_GNRC_CD,
    f.CLM_PTNT_RSDNC_CD,
    f.CLM_LTC_DSPNSNG_MTHD_CD,
    f.CLM_CMPND_CD,
    f.CLM_LINE_DAYS_SUPLY_QTY,
    f.CLM_LINE_RX_FILL_NUM,
    f.CLM_DAW_PROD_SLCTN_CD,
    f.CLM_DRUG_CVRG_STUS_CD,
    f.CLM_CTSTRPHC_CVRG_IND_CD,
    f.CLM_DSPNSNG_STUS_CD,
]

SAMPLE_NAME_BY_CLAIM_TYPES: dict[tuple[int, ...], str] = {
    tuple(PHARMACY_CDS): "eob-pharmacy.json",
    # professional
    tuple(ADJUDICATED_PROFESSIONAL_CARRIER_NCH_CDS): "eob-carrier-nch.json",
    tuple(ADJUDICATED_PROFESSIONAL_DME_NCH_CDS): "eob-dme-nch.json",
    tuple(MCS_SS_CDS): "eob-carrier-mcs-ss.json",
    tuple(VMS_SS_CDS): "eob-vms-ss.json",
    # institutional
    tuple(INSTITUTIONAL_HHA_NCH_CD): "eob-hha-nch.json",
    tuple(INSTITUTIONAL_SNF_NCH_CDS): "eob-snf-nch.json",
    tuple(INSTITUTIONAL_OUTPATIENT_NCH_CD): "eob-outpatient-nch.json",
    tuple(INSTITUTIONAL_HOSPICE_NCH_CD): "eob-hospice-nch.json",
    tuple(INSTITUTIONAL_INPATIENT_NCH_CD): "eob-inpatient-nch.json",
    tuple(INSTITUTIONAL_MA_NCH_CDS): "eob-ma-nch.json",
    tuple(FISS_SS_CDS): "eob-fiss-ss.json",
    tuple(INSTITUTIONAL_HOSPICE_ELECTION_CDS): "eob-hospice-election.json",
}


class Result:
    def __init__(self, result_json: dict[str, Any], output_file: str) -> None:
        self.result_json = result_json
        self.output_file = output_file

    result_json: dict[str, Any]
    output_file: str


class SampleGenerator:
    def __init__(self, source_directory: str, output_directory: str) -> None:
        self.source_directory = source_directory
        self.output_directory = output_directory

    def run(self, clm_uniq_id: str) -> None:
        """Generate EOB sample JSON from SYNTHETIC_EOB.csv based on claim unique ID."""
        print(f"Generating EOB sample for claim unique ID: {clm_uniq_id}")
        print(f"Source Directory: {self.source_directory}")
        if not Path(self.source_directory).exists():
            print("Source directory not found. Run the generator or this will not go well.")
            sys.exit(1)

        claim_row = self.read_clm(clm_uniq_id)
        claim_type_raw = claim_row.get(f.CLM_TYPE_CD)

        if not claim_type_raw:
            print("Claim type not found. Exiting.")
            sys.exit(1)

        claim_type = int(claim_type_raw)
        result = self.create_base(
            clm_uniq_id=clm_uniq_id,
            clm_type_cd=claim_type,
            claim_row=claim_row,
            destination_file_name=sample_name_for_claim_type(
                SAMPLE_NAME_BY_CLAIM_TYPES, claim_type
            ),
        )
        # type specific line joins
        if claim_type in PHARMACY_CDS:
            self.add_rx_line(claim_row=claim_row, result=result)
            result.result_json["resourceType"] = "ExplanationOfBenefit-Pharmacy"
        elif claim_type in MCS_SS_CDS:
            self.add_mcs_lines(claim_row=claim_row, result=result)
            self.add_fiss_lines(claim_row=claim_row, result=result)
        elif claim_type in ADJUDICATED_PROFESSIONAL_NCH_CDS:
            print("found Carrier or Carrier DME -- no special joins")
        # INST and fall back for known claim types that we do not have a special sample for
        elif claim_type in [*INSTITUTIONAL_CDS, *VMS_SS_CDS]:
            self.add_instnl(claim_row=claim_row, result=result)
            self.add_proc_lines(claim_row=claim_row, result=result)
            self.add_clm_values(claim_row=claim_row, result=result)
            if claim_type in FISS_SS_CDS:
                self.add_fiss_lines(claim_row=claim_row, result=result)
        else:
            print("Unknown Type")
            sys.exit(1)

        output_path = Path(result.output_file)
        output_path.parent.mkdir(parents=True, exist_ok=True)

        with Path(result.output_file).open(mode="w", encoding="utf-8") as out_file:
            json.dump(result.result_json, out_file, indent=2)

        print(f"Successfully generated sample JSON: {result.output_file}")

    def create_base(
        self,
        clm_uniq_id: str,
        clm_type_cd: int,
        claim_row: dict[str, str],
        destination_file_name: str,
    ) -> Result:
        prod_lines = self.read_prod_lines(claim_row)

        diagnoses_lines = [
            {
                "ROW_NUM": f"{prod_lines.index(prod_line) + 1}",
                **{col: extract_col_str(prod_line, col) for col in DIAG_COL},
            }
            for prod_line in (prod_lines or [])
        ]

        prfnl = self.read_prfnl(clm_row=claim_row)
        lctn_hist = self.read_lctn_hist(clm_row=claim_row)
        dcmtn = self.read_dcmtn(clm_row=claim_row)
        sig_line = self.read_sig_line(str(claim_row.get(f.CLM_DT_SGNTR_SK, "")).strip())
        # Resolve the prescribing provider's last name using the retained
        # generic provider identifier instead of the removed NPI field.
        provider_id = str(claim_row.get(f.CLM_PRSBNG_PRVDR_GNRC_ID_NUM, "")).strip()
        provider_qualifier = str(claim_row.get(f.PRVDR_PRSBNG_ID_QLFYR_CD, "")).strip()

        prov_row = (
            self.read_provider(provider_id) if provider_qualifier == "01" and provider_id else {}
        )
        clm_sbmtr_cntrct_num = str(claim_row.get(f.CLM_SBMTR_CNTRCT_NUM, "")).strip()
        clm_sbmtr_cntrct_pbp_num = str(claim_row.get(f.CLM_SBMTR_CNTRCT_PBP_NUM, "")).strip()

        ctr_pbp_row = self.read_pbp(clm_sbmtr_cntrct_num, clm_sbmtr_cntrct_pbp_num)

        output_json = {
            "resourceType": "ExplanationOfBenefitBase",
            "id": str(clm_uniq_id.replace("-", "")).strip(),
            "lastUpdated": extract_col_str(claim_row, f.IDR_UPDT_TS),
            f.CLM_TYPE_CD: clm_type_cd,
            **{col: extract_col_str(claim_row, col) for col in CLM_COL},
            **{col: extract_col_str(prov_row, col) for col in PROV_COL},
            **{col: extract_col_str(ctr_pbp_row, col) for col in CTN_PBP_COL},
            "diagnoses": diagnoses_lines,
            "supportingInfoComponents": [],
            "lineItemComponents": ClmLineBuilder(
                self.source_directory, claim_row
            ).build_line_items(),
            "profComponents": {
                **{col: extract_col_str(prfnl, col) for col in PROF_COMP_COL},
            },
            **{col: extract_col_str(dcmtn, col) for col in DCSTN_COL},
            **{col: extract_col_str(sig_line, col) for col in SIG_LINE_COL},
            **{col: extract_col_str(lctn_hist, col) for col in LCTN_COL},
            # these next two are in CLM_RLT_OCRNC_SGNTR_MBR_POC.csv which is read an manipulated
            #  by augment elements we will eventually deprecate that program into here
            # for now we will hard code for the sample
            f.CLM_OCRNC_SGNTR_SK: "118815",
            f.CLM_RLT_OCRNC_SGNTR_SK: "119817",
        }

        return Result(
            result_json=output_json, output_file=f"{self.output_directory}/{destination_file_name}"
        )

    def add_rx_line(self, claim_row: dict[str, str], result: Result) -> None:
        rx_line = self.read_rx_line(claim_row)
        result.result_json["lineItemComponents"][0].update(
            {
                "isCompound": str(extract_col_str(rx_line, f.CLM_CMPND_CD) == "2").lower(),
                **{col: extract_col_str(rx_line, col) for col in RX_LINE_COL},
            }
        )

    def add_instnl(self, claim_row: dict[str, str], result: Result) -> None:
        instnl = self.read_instnl(clm_row=claim_row)
        result.result_json["institutionalComponents"] = {
            col: extract_col_str(instnl, col) for col in INST_COL
        }

    def add_clm_values(self, claim_row: dict[str, str], result: Result) -> None:
        claim_values = [
            {col: extract_col_str(val_line, col) for col in CLM_VAL_COL}
            for val_line in self.read_clm_val(clm_line=claim_row)
        ]
        result.result_json["claimValues"] = claim_values

    def add_proc_lines(self, claim_row: dict[str, str], result: Result) -> None:
        procedure_lines = [
            {col: extract_col_str(prod_line, col) for col in PROC_COL}
            for prod_line in (self.read_prod_lines(claim_row) or [])
        ]
        result.result_json["procedures"] = procedure_lines

    def read_clm(self, clm_uniq_id: str) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM,
            not_found_fail=True,
            params=[Param(f.CLM_UNIQ_ID, clm_uniq_id)],
        )

    def read_provider(self, provider_npi: str) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_PRVDR_HSTRY,
            not_found_fail=False,
            params=[Param(f.PRVDR_NPI_NUM, provider_npi)],
        )

    def read_sig_line(self, clm_dt_sgntr_sk: str) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_DT_SGNTR,
            not_found_fail=False,
            params=[Param(f.CLM_DT_SGNTR_SK, clm_dt_sgntr_sk)],
        )

    def read_pbp(self, clm_sbmtr_cntrct_num: str, clm_sbmtr_cntrct_pbp_num: str) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CNTRCT_PBP_NUM,
            not_found_fail=False,
            params=[
                Param(f.CLM_SBMTR_CNTRCT_NUM, clm_sbmtr_cntrct_num),
                Param(f.CLM_SBMTR_CNTRCT_PBP_NUM, clm_sbmtr_cntrct_pbp_num),
            ],
        )

    def read_instnl(self, clm_row: dict[str, str]) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_INSTNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_prfnl(self, clm_row: dict[str, str]) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_PRFNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_lctn_hist(self, clm_row: dict[str, str]) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LCTN_HSTRY,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_dcmtn(self, clm_row: dict[str, str]) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_DCMTN,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_rx_line(self, clm_line: dict[str, str]) -> dict[str, str]:
        return read_single_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_RX,
            not_found_fail=True,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def read_prod_lines(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_PROD,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def read_instnl_lines(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_INSTNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def read_prfnl_lines(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_PRFNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def read_mcs_lines(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_MCS,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def add_mcs_lines(self, claim_row: dict[str, str], result: Result) -> None:
        mcs_lines = self.read_mcs_lines(clm_line=claim_row)
        line_items: list[dict[str, Any]] = result.result_json["lineItemComponents"] or []
        for line_item in line_items:
            mcs_found = [
                mcs_line
                for mcs_line in mcs_lines
                if extract_col_str(mcs_line, f.CLM_LINE_NUM) == line_item[f.CLM_LINE_NUM]
            ]
            if mcs_found:
                line_item[f.CLM_LINE_PRFRMG_PRVDR_LCLTY_CD] = extract_col_str(
                    mcs_found[0], f.CLM_LINE_PRFRMG_PRVDR_LCLTY_CD
                )
                line_item[f.CLM_LINE_HCT_LVL_NUM] = extract_col_str(
                    mcs_found[0], f.CLM_LINE_HCT_LVL_NUM
                )
                line_item[f.CLM_LINE_HGB_LVL_NUM] = extract_col_str(
                    mcs_found[0], f.CLM_LINE_HGB_LVL_NUM
                )
                line_item[f.CLM_LINE_RBNDLG_CRTFCTN_NUM] = extract_col_str(
                    mcs_found[0], f.CLM_LINE_RBNDLG_CRTFCTN_NUM
                )

    def read_fiss_lines(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_FISS,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )

    def add_fiss_lines(self, claim_row: dict[str, str], result: Result) -> None:
        fiss_lines = self.read_fiss_lines(clm_line=claim_row)
        line_items: list[dict[str, Any]] = result.result_json["lineItemComponents"] or []
        for line_item in line_items:
            fiss_found = [
                fiss_line
                for fiss_line in fiss_lines
                if extract_col_str(fiss_line, f.CLM_LINE_NUM) == line_item[f.CLM_LINE_NUM]
            ]
            if fiss_found:
                line_item[f.CLM_LINE_MSP_COINSRNC_AMT] = extract_col_str(
                    fiss_found[0], f.CLM_LINE_MSP_COINSRNC_AMT
                )

    def read_clm_val(self, clm_line: dict[str, str]) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_VAL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, clm_line[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, clm_line[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, clm_line[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, clm_line[f.CLM_NUM_SK]),
            ],
        )
