from model_common import columns as f
from model_common.synthetic_files import (
    SYNTHETIC_CLM_LINE,
    SYNTHETIC_CLM_LINE_DCMTN,
    SYNTHETIC_CLM_LINE_INSTNL,
    SYNTHETIC_CLM_LINE_PRFNL,
)

from .param import Param
from .util import (
    extract_col_str,
    find_ansi_sgntr_field_by_line_num_sk,
    find_field_in_line_by_num,
    read_multi_line_file,
)

CLM_LINE_COL = [
    f.CLM_LINE_NUM,
    f.CLM_LINE_ALOWD_CHRG_AMT,
    f.CLM_LINE_ANSTHSA_UNIT_CNT,
    f.CLM_LINE_BENE_PD_AMT,
    f.CLM_LINE_BENE_PMT_AMT,
    f.CLM_LINE_BLOOD_DDCTBL_AMT,
    f.CLM_LINE_CVRD_PD_AMT,
    f.CLM_LINE_DGNS_CD,
    f.CLM_LINE_FROM_DT,
    f.CLM_LINE_HCPCS_CD,
    f.CLM_LINE_MDCR_COINSRNC_AMT,
    f.CLM_LINE_MDCR_DDCTBL_AMT,
    f.CLM_LINE_NCVRD_CHRG_AMT,
    f.CLM_LINE_NDC_CD,
    f.CLM_LINE_NDC_QTY,
    f.CLM_LINE_PMD_UNIQ_TRKNG_NUM,
    f.CLM_LINE_PRVDR_PMT_AMT,
    f.CLM_LINE_REV_CTR_CD,
    f.CLM_LINE_RX_NUM,
    f.CLM_LINE_SBMT_CHRG_AMT,
    f.CLM_LINE_SRVC_UNIT_QTY,
    f.CLM_LINE_THRU_DT,
    f.CLM_POS_CD,
    f.CLM_RNDRG_FED_PRVDR_SPCLTY_CD,
    f.CLM_RNDRG_PRVDR_PRTCPTG_CD,
    f.CLM_RNDRG_PRVDR_NPI_NUM,
    f.CLM_RNDRG_PRVDR_TAX_NUM,
    f.CLM_RNDRG_PRVDR_TYPE_CD,
    f.GEO_RNDRG_SSA_STATE_CD,
    f.HCPCS_1_MDFR_CD,
    f.HCPCS_2_MDFR_CD,
    f.HCPCS_3_MDFR_CD,
    f.HCPCS_4_MDFR_CD,
    f.HCPCS_5_MDFR_CD,
    f.PRVDR_RNDRNG_PRVDR_NPI_NUM,
    f.CLM_LINE_OTHR_TP_PD_AMT,
    f.CLM_LINE_NCVRD_PD_AMT,
    f.CLM_FAC_PRVDR_OSCAR_NUM,
]

PRFNL_LINE_COL = [
    f.CLM_SUPLR_TYPE_CD,
    f.CLM_BENE_PRMRY_PYR_PD_AMT,
    f.CLM_FED_TYPE_SRVC_CD,
    f.CLM_LINE_CARR_CLNCL_CHRG_AMT,
    f.CLM_LINE_CARR_CLNCL_LAB_NUM,
    f.CLM_LINE_CARR_HPSA_SCRCTY_CD,
    f.CLM_LINE_CARR_PSYCH_OT_LMT_AMT,
    f.CLM_LINE_HCT_HGB_RSLT_NUM,
    f.CLM_LINE_HCT_HGB_TYPE_CD,
    f.CLM_LINE_NDC_QTY_QLFYR_CD,
    f.CLM_LINE_PRFNL_DME_PRICE_AMT,
    f.CLM_LINE_DMERC_SCRN_SVGS_AMT,
    f.CLM_LINE_PRFNL_INTRST_AMT,
    f.CLM_LINE_PRFNL_MTUS_CNT,
    f.CLM_MDCR_PRMRY_PYR_ALOWD_AMT,
    f.CLM_PHYSN_ASTNT_CD,
    f.CLM_PMT_80_100_CD,
    f.CLM_PRCNG_LCLTY_CD,
    f.CLM_PRCSG_IND_CD,
    f.CLM_PRMRY_PYR_CD,
    f.CLM_PRVDR_SPCLTY_CD,
    f.CLM_SRVC_DDCTBL_SW,
]

INST_LINE_COL = [
    f.CLM_ANSI_SGNTR_SK,
    f.CLM_DDCTBL_COINSRNC_CD,
    f.CLM_LINE_INSTNL_ADJSTD_AMT,
    f.CLM_LINE_INSTNL_MSP1_PD_AMT,
    f.CLM_LINE_INSTNL_MSP2_PD_AMT,
    f.CLM_LINE_INSTNL_RATE_AMT,
    f.CLM_LINE_INSTNL_RDCD_AMT,
    f.CLM_LINE_INSTNL_REV_CTR_DT,
    f.CLM_LINE_ADD_ON_PYMT_AMT,
    f.CLM_LINE_NON_EHR_RDCTN_AMT,
    f.CLM_LINE_NDC_QTY_QLFYR_CD,
    f.CLM_MTUS_IND_CD,
    f.CLM_OTAF_ONE_IND_CD,
    f.CLM_REV_APC_HIPPS_CD,
    f.CLM_REV_CNTR_TDAPA_AMT,
    f.CLM_REV_CNTR_STUS_CD,
    f.CLM_REV_PMT_MTHD_CD,
    f.CLM_REV_PACKG_IND_CD,
    f.CLM_REV_DSCNT_IND_CD,
]

ANSI_SGNTR_COL = [
    f.CLM_1_REV_CNTR_ANSI_GRP_CD,
    f.CLM_1_REV_CNTR_ANSI_RSN_CD,
    f.CLM_2_REV_CNTR_ANSI_GRP_CD,
    f.CLM_2_REV_CNTR_ANSI_RSN_CD,
    f.CLM_3_REV_CNTR_ANSI_GRP_CD,
    f.CLM_3_REV_CNTR_ANSI_RSN_CD,
    f.CLM_4_REV_CNTR_ANSI_GRP_CD,
    f.CLM_4_REV_CNTR_ANSI_RSN_CD,
]

DCMTN_LINE_COL = [
    f.CLM_LINE_PA_UNIQ_TRKNG_NUM,
]


class ClmLineBuilder:
    def __init__(self, source_directory: str, clm_row: dict[str, str]) -> None:
        self.source_directory = source_directory
        self.clm_row = clm_row

    def build_line_items(self) -> list[dict[str, str | None]]:
        clm_lines = self.read_line()
        instnl_lines = self.read_instnl_lines()
        prfnl_lines = self.read_prfnl_lines()
        dcmtn_lines = self.read_dcmtn_lines()
        return [
            {
                # extract <-- CLM_LINE_COLs from line
                **{col: extract_col_str(clm_line, col) for col in CLM_LINE_COL},
                # extract <-- professional line cols linked by line_num
                **{
                    col: find_field_in_line_by_num(prfnl_lines, clm_line, col)
                    for col in PRFNL_LINE_COL
                },
                # extract <-- insitutional line cols linked by line_num
                **{
                    col: find_field_in_line_by_num(instnl_lines, clm_line, col)
                    for col in INST_LINE_COL
                },
                # extract <-- dcmtn line cols linked by line_num
                **{
                    col: find_field_in_line_by_num(dcmtn_lines, clm_line, col)
                    for col in DCMTN_LINE_COL
                },
                # extract <-- ansi_sgntr cols linked by line_num (clm_line -> instl_line)
                # & sk (instl_line.ansi_sgntr_sk --> ansi_sgntr line)
                **{
                    col: find_ansi_sgntr_field_by_line_num_sk(
                        instnl_lines=instnl_lines,
                        clm_line=clm_line,
                        extracted_field=col,
                        source_directory=self.source_directory,
                    )
                    for col in ANSI_SGNTR_COL
                },
            }
            for clm_line in clm_lines
        ]

    def read_line(self) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE,
            not_found_fail=True,
            params=[
                Param(f.GEO_BENE_SK, self.clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, self.clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, self.clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, self.clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_instnl_lines(self) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_INSTNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, self.clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, self.clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, self.clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, self.clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_prfnl_lines(self) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_PRFNL,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, self.clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, self.clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, self.clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, self.clm_row[f.CLM_NUM_SK]),
            ],
        )

    def read_dcmtn_lines(self) -> list[dict[str, str]]:
        return read_multi_line_file(
            source_directory=self.source_directory,
            file_name=SYNTHETIC_CLM_LINE_DCMTN,
            not_found_fail=False,
            params=[
                Param(f.GEO_BENE_SK, self.clm_row[f.GEO_BENE_SK]),
                Param(f.CLM_DT_SGNTR_SK, self.clm_row[f.CLM_DT_SGNTR_SK]),
                Param(f.CLM_TYPE_CD, self.clm_row[f.CLM_TYPE_CD]),
                Param(f.CLM_NUM_SK, self.clm_row[f.CLM_NUM_SK]),
            ],
        )
