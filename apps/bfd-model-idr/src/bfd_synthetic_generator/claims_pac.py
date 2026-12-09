import random
import string
from collections.abc import Callable

import bfd_synthetic_generator.constants as f
from bfd_synthetic_generator.claims_static import (
    TARGET_OCRNC_SPAN_CODES,
    TARGET_RLT_COND_CODES,
    TARGET_RLT_OCRNC_CODES,
    TARGET_SEQUENCE_NUMBERS,
    gen_clm_val_ansi_grp_cd,
    gen_clm_val_ansi_rsn_cd,
)
from bfd_synthetic_generator.claims_util import (
    add_meta_timestamps,
    four_part_key,
    get_ric_cd_for_clm_type_cd,
)
from bfd_synthetic_generator.generator_util import GeneratorUtil
from bfd_synthetic_generator.row_adapter import RowAdapter
from idr_model.claim_type_codes import FISS_SS_CDS, MCS_SS_CDS, VMS_SS_CDS


class PacGeneratorUtil:
    def _prepare_pac_row(
        self,
        init_row: RowAdapter,
        is_pac_predicate: Callable[[], bool],
        exclude_fields_always: set[str],
        exclude_fields_adj: set[str],
    ) -> RowAdapter:
        exclude_fields = (
            exclude_fields_always
            if is_pac_predicate()
            else exclude_fields_always.union(exclude_fields_adj)
        )
        return RowAdapter({k: v for k, v in init_row.kv.items() if k not in exclude_fields})

    def gen_pac_clm(self, init_clm: RowAdapter, gen_utils: GeneratorUtil) -> RowAdapter:
        # This may look strange, and it should because it's a bit of a hack. The original synthetic
        # claims generation for pac CLMs (and other PAC-related tables) copied an entire bene_sk's
        # set of claim tables related to a single claim and selectively changed columns in each
        # table. We must do the same but in a different way, _and_ we need to support
        # regeneration/update of existing _pac CLMs_ as well as generation of new pac CLMs from
        # adjudicated CLMs. To do both we copy the init_clm and conditionally exclude fields that
        # need changed depending on the type of CLM. That way the generation logic is kept to this
        # function that can be called for each type of CLM, and any new pac-related CLM fields can
        # be added here
        init_clm_type_cd = init_clm[f.CLM_TYPE_CD]
        # Always exclude these fields from init_clm. We do this because RowAdapter ignores changes
        # to existing fields, so we could never unset these fields.
        exclude_fields_always = {f.CLM_BLOOD_PT_FRNSH_QTY, f.CLM_NCH_PRMRY_PYR_CD}
        # Exclude these fields if init_clm is adjudicated and we're generating a pac clm from it. We
        # do this so that these fields for an existing adjudicated CLM can be set, or these fields
        # don't exist for pac claims. The combined set of always excluded fields + adjudicated below
        # are used for adjudicated CLMs
        exclude_fields_adj = {
            f.CLM_TYPE_CD,
            f.CLM_UNIQ_ID,
            f.CLM_DT_SGNTR_SK,
            f.GEO_BENE_SK,
            f.CLM_SRC_ID,
            f.META_SRC_SK,
            f.CLM_FINL_ACTN_IND,
            f.CLM_RIC_CD,
            f.CLM_RLT_COND_SGNTR_SK,
            f.CLM_OCRNC_SGNTR_SK,
            f.CLM_RLT_OCRNC_SGNTR_SK,
            f.CLM_NGACO_PBPMT_SW,
            f.CLM_NGACO_PDSCHRG_HCBS_SW,
            f.CLM_NGACO_SNF_WVR_SW,
            f.CLM_NGACO_TLHLTH_SW,
            f.CLM_NGACO_CPTATN_SW,
            f.CLM_ACO_CARE_MGMT_HCBS_SW,
        }
        clm = self._prepare_pac_row(
            init_row=init_clm,
            is_pac_predicate=lambda: init_clm_type_cd > 1010,
            exclude_fields_always=exclude_fields_always,
            exclude_fields_adj=exclude_fields_adj,
        )

        # We use 10**13 - 1 as the 'end' here to so that the generated id will never exceed
        # 13 digits in length which is a constraint for CLM_UNIQ_ID
        clm[f.CLM_UNIQ_ID] = gen_utils.id_gen.numeric_id(
            field=f.CLM_UNIQ_ID, start=-1, end=-(10**13 - 1)
        )

        if init_clm_type_cd in (60, 61, 62, 63, 64):
            clm[f.CLM_TYPE_CD] = random.choices(
                [1011, 2011, 1041, 2041], weights=[0.48, 0.48, 0.02, 0.02]
            )[0]

        if init_clm_type_cd == 40:
            clm[f.CLM_TYPE_CD] = random.choices(
                [1013, 2013, 1071, 2071], weights=[0.48, 0.48, 0.02, 0.02]
            )[0]

        if init_clm_type_cd == 10:
            clm[f.CLM_TYPE_CD] = random.choices(
                [1032, 2032, 1033, 2033], weights=[0.48, 0.48, 0.02, 0.02]
            )[0]

        if init_clm_type_cd == 20:
            clm[f.CLM_TYPE_CD] = random.choice([1021, 2021])

        if init_clm_type_cd == 30:
            clm[f.CLM_TYPE_CD] = random.choice([1018, 2018])

        if init_clm_type_cd == 50:
            clm[f.CLM_TYPE_CD] = random.choices(
                [1081, 2081, 1082, 2082], weights=[0.48, 0.48, 0.02, 0.02]
            )[0]

        if init_clm_type_cd in (71, 72):
            clm[f.CLM_TYPE_CD] = random.choice([1700, 2700])

        if init_clm_type_cd in (81, 82):
            clm[f.CLM_TYPE_CD] = random.choice([1800, 2800])

        pac_clm_type_cd = clm[f.CLM_TYPE_CD]
        if pac_clm_type_cd < 2000:
            clm[f.CLM_FINL_ACTN_IND] = "N"
        else:
            clm[f.CLM_FINL_ACTN_IND] = "Y"

        # We use 10**12 - 1 as the 'end' here to so that the generated id will never exceed
        # 12 digits in length which is a constraint for CLM_DT_SGNTR_SK
        clm[f.CLM_DT_SGNTR_SK] = gen_utils.id_gen.numeric_id(
            field=f.CLM_DT_SGNTR_SK, start=-1, end=-(10**12 - 1)
        )
        clm[f.GEO_BENE_SK] = gen_utils.id_gen.numeric_id(field=f.GEO_BENE_SK)

        clm[f.CLM_PD_STUS_CD] = random.choice(["S", "T", "R", "D", "1", "P", "2", "I"])

        if pac_clm_type_cd in FISS_SS_CDS:
            clm[f.CLM_SRC_ID] = 21000  # FISS
            clm[f.META_SRC_SK] = 1003  # FISS
        elif pac_clm_type_cd in MCS_SS_CDS:
            clm[f.CLM_SRC_ID] = 22000  # MCS
            clm[f.META_SRC_SK] = 1001  # MCS
        elif pac_clm_type_cd in VMS_SS_CDS:
            clm[f.CLM_SRC_ID] = 23000  # VMS
            clm[f.META_SRC_SK] = 1002  # VMS

        if pac_clm_type_cd in FISS_SS_CDS:
            clm[f.CLM_RIC_CD] = get_ric_cd_for_clm_type_cd(pac_clm_type_cd)
        clm[f.CLM_RLT_COND_SGNTR_SK] = gen_utils.id_gen.numeric_id(
            field=f.CLM_RLT_COND_SGNTR_SK, start=-2
        )
        clm[f.CLM_OCRNC_SGNTR_SK] = gen_utils.id_gen.numeric_id(
            field=f.CLM_OCRNC_SGNTR_SK, start=-2
        )
        clm[f.CLM_RLT_OCRNC_SGNTR_SK] = gen_utils.id_gen.numeric_id(
            field=f.CLM_RLT_OCRNC_SGNTR_SK, start=-2
        )

        return clm

    def gen_pac_clm_dt_sgntr(self, clm: RowAdapter, init_clm_dt_sgntr: RowAdapter) -> RowAdapter:
        clm_dt_sgntr = self._prepare_pac_row(
            init_row=init_clm_dt_sgntr,
            # If these match, the initial clm_dt_sgntr is already "pac" in that it's associated with
            # the pac CLM (because this function will be called after the pac CLM is created)
            is_pac_predicate=lambda: (
                clm[f.CLM_DT_SGNTR_SK] == init_clm_dt_sgntr.get(f.CLM_DT_SGNTR_SK)
            ),
            exclude_fields_always={
                f.CLM_MDCR_EXHSTD_DT,
                f.CLM_NCVRD_FROM_DT,
                f.CLM_NCVRD_THRU_DT,
                f.CLM_NCH_WKLY_PROC_DT,
                f.CLM_ACTV_CARE_THRU_DT,
            },
            exclude_fields_adj={f.CLM_DT_SGNTR_SK},
        )
        clm_dt_sgntr[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        return clm_dt_sgntr

    def gen_clm_fiss(self, clm: RowAdapter, init_clm_fiss: RowAdapter | None = None) -> RowAdapter:
        # CLM_FISS and CLM_LCTN_HSTRY are unique in that they don't exist for adjudicated claims, so
        # we don't need to "prepare" a pac RowAdapter, we just create an empty one if none is
        # provided
        clm_fiss = init_clm_fiss or RowAdapter({})
        clm_fiss[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_fiss[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_fiss[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_fiss[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_fiss[f.CLM_PPS_IND] = random.choice(["N", "Y"])

        add_meta_timestamps(clm_fiss, clm)

        return clm_fiss

    def gen_clm_lctn_hstry(
        self, clm: RowAdapter, init_clm_lctn_hstry: RowAdapter | None = None
    ) -> RowAdapter:
        clm_lctn_hstry = init_clm_lctn_hstry or RowAdapter({})
        clm_lctn_hstry[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_lctn_hstry[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_lctn_hstry[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_lctn_hstry[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_lctn_hstry[f.CLM_LCTN_CD_SQNC_NUM] = "1"
        clm_lctn_hstry[f.CLM_AUDT_TRL_STUS_CD] = random.choice(
            [
                "A",
                "F",
                "I",
                "S",
                "M",
                "P",
                "R",
                "D",
                "T",
                "U",
                "1",
                "2",
                "4",
                "8",
            ]
        )
        clm_lctn_hstry[f.CLM_AUDT_TRL_LCTN_CD] = random.choice(
            [
                "060",
                "052",
                "001",
                "070",
                "067",
                "065",
                "B0100",
                "B9000",
                "B9099",
                "B9997",
                "B9996",
                "053",
                "076",
                "062",
            ]
        )

        add_meta_timestamps(clm_lctn_hstry, clm)

        return clm_lctn_hstry

    def gen_pac_clm_line(self, clm: RowAdapter, init_clm_line: RowAdapter) -> RowAdapter:
        clm_line = self._prepare_pac_row(
            init_row=init_clm_line,
            is_pac_predicate=lambda: init_clm_line[f.CLM_TYPE_CD] > 1010,
            exclude_fields_always={
                f.CLM_LINE_PMD_UNIQ_TRKNG_NUM,
                f.CLM_LINE_ANSTHSA_UNIT_CNT,
                f.CLM_RNDRG_PRVDR_PRTCPTG_CD,
            },
            exclude_fields_adj={
                f.CLM_LINE_NUM,
                f.CLM_UNIQ_ID,
                f.GEO_BENE_SK,
                f.CLM_DT_SGNTR_SK,
                f.CLM_TYPE_CD,
                f.CLM_LINE_NGACO_PBPMT_SW,
                f.CLM_LINE_NGACO_PDSCHRG_HCBS_SW,
                f.CLM_LINE_NGACO_SNF_WVR_SW,
                f.CLM_LINE_NGACO_TLHLTH_SW,
                f.CLM_LINE_NGACO_CPTATN_SW,
                f.CLM_LINE_ACO_CARE_MGMT_HCBS_SW,
            },
        )
        clm_line[f.CLM_LINE_NUM] = init_clm_line[f.CLM_LINE_NUM]
        clm_line[f.CLM_UNIQ_ID] = clm[f.CLM_UNIQ_ID]
        clm_line[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        return clm_line

    def gen_pac_clm_line_dcmtn(
        self,
        clm: RowAdapter,
        clm_line_num: int,
        tracking_num: str,
        init_clm_line_dcmtn: RowAdapter | None = None,
    ) -> RowAdapter:
        clm_line_dcmtn = init_clm_line_dcmtn or RowAdapter({})
        clm_line_dcmtn[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line_dcmtn[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line_dcmtn[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_line_dcmtn[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_line_dcmtn[f.CLM_LINE_PA_UNIQ_TRKNG_NUM] = tracking_num
        clm_line_dcmtn[f.CLM_LINE_NUM] = clm_line_num

        add_meta_timestamps(clm_line_dcmtn, clm)

        return clm_line_dcmtn

    def gen_pac_clm_line_instnl(
        self, clm: RowAdapter, init_clm_line_instnl: RowAdapter
    ) -> RowAdapter:
        clm_line_instnl = self._prepare_pac_row(
            init_row=init_clm_line_instnl,
            is_pac_predicate=lambda: init_clm_line_instnl[f.GEO_BENE_SK] == clm[f.GEO_BENE_SK],
            exclude_fields_always={
                f.CLM_ANSI_SGNTR_SK,
                f.CLM_OTAF_ONE_IND_CD,
                f.CLM_REV_CNTR_STUS_CD,
            },
            exclude_fields_adj={f.GEO_BENE_SK, f.CLM_DT_SGNTR_SK, f.CLM_TYPE_CD},
        )
        clm_line_instnl[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line_instnl[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line_instnl[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        return clm_line_instnl

    def gen_pac_clm_line_prfnl(
        self, clm: RowAdapter, init_clm_line_prfnl: RowAdapter
    ) -> RowAdapter:
        clm_line_prfnl = self._prepare_pac_row(
            init_row=init_clm_line_prfnl,
            is_pac_predicate=lambda: init_clm_line_prfnl[f.GEO_BENE_SK] == clm[f.GEO_BENE_SK],
            exclude_fields_always={
                f.CLM_MTUS_IND_CD,
                f.CLM_PRCNG_LCLTY_CD,
                f.CLM_PHYSN_ASTNT_CD,
                f.CLM_LINE_PRFNL_MTUS_CNT,
                f.CLM_LINE_CARR_HPSA_SCRCTY_CD,
                f.CLM_PRMRY_PYR_CD,
                f.CLM_FED_TYPE_SRVC_CD,
                f.CLM_PMT_80_100_CD,
                f.CLM_PRCSG_IND_CD,
                f.CLM_PRVDR_SPCLTY_CD,
            },
            exclude_fields_adj={f.GEO_BENE_SK, f.CLM_DT_SGNTR_SK, f.CLM_TYPE_CD},
        )
        clm_line_prfnl[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line_prfnl[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line_prfnl[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        return clm_line_prfnl

    def gen_pac_clm_val(self, clm: RowAdapter, init_clm_val: RowAdapter) -> RowAdapter:
        clm_val = self._prepare_pac_row(
            init_row=init_clm_val,
            is_pac_predicate=lambda: init_clm_val[f.GEO_BENE_SK] == clm[f.GEO_BENE_SK],
            exclude_fields_always=set(),
            exclude_fields_adj={f.GEO_BENE_SK, f.CLM_DT_SGNTR_SK, f.CLM_TYPE_CD},
        )
        clm_val[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_val[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_val[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_val[f.CLM_VAL_ANSI_RSN_CD] = gen_clm_val_ansi_rsn_cd()
        clm_val[f.CLM_VAL_ANSI_GRP_CD] = gen_clm_val_ansi_grp_cd()

        return clm_val

    def gen_pac_clm_instnl(self, clm: RowAdapter, init_clm_instnl: RowAdapter) -> RowAdapter:
        clm_instnl = self._prepare_pac_row(
            init_row=init_clm_instnl,
            is_pac_predicate=lambda: init_clm_instnl[f.GEO_BENE_SK] == clm[f.GEO_BENE_SK],
            exclude_fields_always={
                f.CLM_MDCR_IP_BENE_DDCTBL_AMT,
                f.CLM_MDCR_INSTNL_PRMRY_PYR_AMT,
                f.CLM_PPS_IND_CD,
                f.CLM_MDCR_HOSPC_PRD_CNT,
                f.CLM_INSTNL_DRG_OUTLIER_AMT,
                f.CLM_MDCR_HHA_TOT_VISIT_CNT,
                f.CLM_HHA_LUP_IND_CD,
                f.CLM_HHA_RFRL_CD,
                f.CLM_MDCR_INSTNL_BENE_PD_AMT,
            },
            exclude_fields_adj={f.GEO_BENE_SK, f.CLM_DT_SGNTR_SK, f.CLM_TYPE_CD},
        )
        clm_instnl[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_instnl[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_instnl[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        return clm_instnl

    def gen_pac_clm_prfnl(
        self, gen_utils: GeneratorUtil, clm: RowAdapter, init_clm_prfnl: RowAdapter
    ) -> RowAdapter:
        clm_prfnl = self._prepare_pac_row(
            init_row=init_clm_prfnl,
            is_pac_predicate=lambda: four_part_key(init_clm_prfnl) == four_part_key(clm),
            exclude_fields_always=set(),
            exclude_fields_adj={
                f.CLM_CARR_PMT_DNL_CD,
                f.CLM_MDCR_PRFNL_PRMRY_PYR_AMT,
                f.CLM_MDCR_PRFNL_PRVDR_ASGNMT_SW,
                f.CLM_CLNCL_TRIL_NUM,
                f.GEO_BENE_SK,
                f.CLM_DT_SGNTR_SK,
                f.CLM_TYPE_CD,
                f.CLM_NUM_SK,
                f.IDR_INSRT_TS,
                f.IDR_UPDT_TS,
            },
        )

        # HACK: This is a straight-up copy of the adjudicated generator, but we have some
        # test-samples pac CLMs with CLM_PRFNL row(s) that we need to regenerate
        clm_prfnl[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_prfnl[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_prfnl[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_prfnl[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_prfnl[f.CLM_CARR_PMT_DNL_CD] = random.choice(
            gen_utils.code_systems[f.CLM_CARR_PMT_DNL_CD]
        )
        clm_prfnl[f.CLM_MDCR_PRFNL_PRMRY_PYR_AMT] = round(random.uniform(10, 1000), 2)
        clm_prfnl[f.CLM_MDCR_PRFNL_PRVDR_ASGNMT_SW] = random.choice(
            gen_utils.code_systems[f.CLM_MDCR_PRFNL_PRVDR_ASGNMT_SW]
        )
        clm_prfnl[f.CLM_CLNCL_TRIL_NUM] = str(random.randint(0, 10000))

        add_meta_timestamps(clm_prfnl, clm)

        return clm_prfnl

    def gen_pac_clm_line_mcs(
        self,
        clm: RowAdapter,
        clm_line_num: int,
        init_clm_line_mcs: RowAdapter | None = None,
    ) -> RowAdapter:
        clm_line_mcs = init_clm_line_mcs or RowAdapter({})

        clm_line_mcs[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line_mcs[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line_mcs[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_line_mcs[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_line_mcs[f.CLM_LINE_NUM] = clm_line_num
        clm_line_mcs[f.CLM_LINE_PRFRMG_PRVDR_LCLTY_CD] = random.choice(
            [
                "A4",
                "AE",
                "95",
                "45",
            ]
        )
        clm_line_mcs[f.CLM_LINE_RBNDLG_CRTFCTN_NUM] = random.choice(
            [
                "11D1111111",
                "22D2222222",
            ]
        )
        clm_line_mcs[f.CLM_LINE_HCT_LVL_NUM] = round(random.uniform(30, 45), 1)
        clm_line_mcs[f.CLM_LINE_HGB_LVL_NUM] = round(random.uniform(12, 20), 1)

        add_meta_timestamps(clm_line_mcs, clm)
        return clm_line_mcs

    def gen_pac_clm_line_fiss(
        self,
        clm: RowAdapter,
        clm_line_num: int,
        init_clm_line_fiss: RowAdapter,
    ) -> RowAdapter:
        clm_line_fiss = init_clm_line_fiss or RowAdapter({})

        clm_line_fiss[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_line_fiss[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_line_fiss[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]
        clm_line_fiss[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_line_fiss[f.CLM_LINE_NUM] = clm_line_num
        clm_line_fiss[f.CLM_LINE_MSP_COINSRNC_AMT] = round(random.uniform(5, 100), 2)

        add_meta_timestamps(clm_line_fiss, clm)
        return clm_line_fiss

    def gen_pac_clm_dcmtn(
        self,
        clm: RowAdapter,
        gen_utils: GeneratorUtil,
        init_clm_dcmtn: RowAdapter | None = None,
    ) -> RowAdapter:
        if not init_clm_dcmtn:
            init_clm_dcmtn = RowAdapter({})

        clm_dcmtn = self._prepare_pac_row(
            init_row=init_clm_dcmtn,
            is_pac_predicate=lambda: four_part_key(init_clm_dcmtn) == four_part_key(clm),
            exclude_fields_always=set(),
            exclude_fields_adj={
                f.CLM_NRLN_RIC_CD,
                f.CLM_PTNT_CNTL_NUM,
                f.GEO_BENE_SK,
                f.CLM_DT_SGNTR_SK,
                f.CLM_TYPE_CD,
                f.CLM_NUM_SK,
                f.IDR_INSRT_TS,
                f.IDR_UPDT_TS,
            },
        )
        clm_dcmtn[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_dcmtn[f.CLM_NUM_SK] = clm[f.CLM_NUM_SK]
        clm_dcmtn[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_dcmtn[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        # CLM_RIC_CDs are generally tied to the claim type code.
        ric_cd = get_ric_cd_for_clm_type_cd(clm[f.CLM_TYPE_CD])
        if ric_cd:
            clm_dcmtn[f.CLM_NRLN_RIC_CD] = ric_cd

        clm_dcmtn[f.CLM_PTNT_CNTL_NUM] = gen_utils.id_gen.multipart_id(
            field=f.CLM_PTNT_CNTL_NUM,
            parts=[(string.digits, 14), (string.ascii_uppercase, 3)],
        )

        add_meta_timestamps(clm_dcmtn, clm)

        return clm_dcmtn

    def gen_pac_clm_prod(self, clm: RowAdapter, init_clm_prod: RowAdapter) -> RowAdapter:
        clm_prod = self._prepare_pac_row(
            init_row=init_clm_prod,
            is_pac_predicate=lambda: init_clm_prod[f.GEO_BENE_SK] == clm[f.GEO_BENE_SK],
            exclude_fields_always=set(),
            exclude_fields_adj={f.GEO_BENE_SK, f.CLM_DT_SGNTR_SK, f.CLM_TYPE_CD},
        )
        clm_prod[f.GEO_BENE_SK] = clm[f.GEO_BENE_SK]
        clm_prod[f.CLM_DT_SGNTR_SK] = clm[f.CLM_DT_SGNTR_SK]
        clm_prod[f.CLM_TYPE_CD] = clm[f.CLM_TYPE_CD]

        return clm_prod

    def gen_pac_clm_rlt_cond_sgntr_mbr(
        self,
        clm: RowAdapter,
        init_clm_rlt_cond_sgntr_mbr: RowAdapter,
        gen_utils: GeneratorUtil,
    ) -> RowAdapter:
        if not init_clm_rlt_cond_sgntr_mbr:
            init_clm_rlt_cond_sgntr_mbr = RowAdapter({})

        clm_rlt_cond_sgntr_mbr = self._prepare_pac_row(
            init_row=init_clm_rlt_cond_sgntr_mbr,
            is_pac_predicate=lambda: (
                f.CLM_RLT_COND_SGNTR_SK in init_clm_rlt_cond_sgntr_mbr
                and init_clm_rlt_cond_sgntr_mbr[f.CLM_RLT_COND_SGNTR_SK]
                == clm[f.CLM_RLT_COND_SGNTR_SK]
            ),
            exclude_fields_always=set(),
            exclude_fields_adj={
                f.CLM_RLT_COND_SGNTR_SK,
                f.CLM_RLT_COND_SGNTR_SQNC_NUM,
                f.CLM_RLT_COND_CD,
                f.CLM_IDR_LD_DT,
                f.CLM_UNIQ_ID,
                f.IDR_INSRT_TS,
                f.IDR_UPDT_TS,
            },
        )
        clm_rlt_cond_sgntr_mbr[f.CLM_RLT_COND_SGNTR_SK] = (
            clm[f.CLM_RLT_COND_SGNTR_SK]
            if clm[f.CLM_RLT_COND_SGNTR_SK] < -1
            else gen_utils.id_gen.numeric_id(field=f.CLM_RLT_COND_SGNTR_SK, start=-2)
        )
        clm_rlt_cond_sgntr_mbr[f.CLM_RLT_COND_SGNTR_SQNC_NUM] = random.choice(
            TARGET_SEQUENCE_NUMBERS
        )
        clm_rlt_cond_sgntr_mbr[f.CLM_RLT_COND_CD] = random.choice(TARGET_RLT_COND_CODES)

        add_meta_timestamps(clm_rlt_cond_sgntr_mbr, clm)

        return clm_rlt_cond_sgntr_mbr

    def gen_pac_clm_ocrnc_sgntr_mbr(
        self,
        clm: RowAdapter,
        init_clm_ocrnc_sgntr_mbr: RowAdapter,
        gen_utils: GeneratorUtil,
    ) -> RowAdapter:
        clm_ocrnc_sgntr_mbr = self._prepare_pac_row(
            init_row=init_clm_ocrnc_sgntr_mbr,
            is_pac_predicate=lambda: (
                f.CLM_UNIQ_ID in init_clm_ocrnc_sgntr_mbr
                and init_clm_ocrnc_sgntr_mbr[f.CLM_UNIQ_ID] == clm[f.CLM_UNIQ_ID]
            ),
            exclude_fields_always=set(),
            exclude_fields_adj={
                f.CLM_OCRNC_SGNTR_SK,
                f.CLM_OCRNC_SGNTR_SQNC_NUM,
                f.CLM_OCRNC_SPAN_CD,
                f.CLM_OCRNC_SPAN_FROM_DT,
                f.CLM_OCRNC_SPAN_THRU_DT,
                f.CLM_IDR_LD_DT,
                f.CLM_UNIQ_ID,
                f.IDR_INSRT_TS,
                f.IDR_UPDT_TS,
            },
        )
        clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SGNTR_SK] = (
            clm[f.CLM_OCRNC_SGNTR_SK]
            if clm[f.CLM_OCRNC_SGNTR_SK] < -1
            else gen_utils.id_gen.numeric_id(field=f.CLM_OCRNC_SGNTR_SK, start=-2)
        )
        clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SGNTR_SQNC_NUM] = random.choice(TARGET_SEQUENCE_NUMBERS)
        clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_CD] = random.choice(TARGET_OCRNC_SPAN_CODES)

        # add from and thru dates
        if random.choice([0, 1]):
            if clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_CD] == "70":
                clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_FROM_DT] = (
                    clm[f.CLM_FROM_DT] if clm[f.CLM_THRU_DT] else "1000-01-01"
                )
            else:
                clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_FROM_DT] = clm[f.CLM_THRU_DT]
            clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_THRU_DT] = clm[f.CLM_THRU_DT] or "1000-01-01"
        else:
            clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_FROM_DT] = "1000-01-01"
            clm_ocrnc_sgntr_mbr[f.CLM_OCRNC_SPAN_THRU_DT] = "1000-01-01"

        add_meta_timestamps(clm_ocrnc_sgntr_mbr, clm)

        return clm_ocrnc_sgntr_mbr

    def gen_pac_clm_rlt_ocrnc_sgntr_mbr(
        self,
        clm: RowAdapter,
        init_clm_rlt_ocrnc_sgntr_mbr: RowAdapter,
        gen_utils: GeneratorUtil,
    ) -> RowAdapter:
        clm_rlt_ocrnc_sgntr_mbr = self._prepare_pac_row(
            init_row=init_clm_rlt_ocrnc_sgntr_mbr,
            is_pac_predicate=lambda: (
                f.CLM_UNIQ_ID in init_clm_rlt_ocrnc_sgntr_mbr
                and init_clm_rlt_ocrnc_sgntr_mbr[f.CLM_UNIQ_ID] == clm[f.CLM_UNIQ_ID]
            ),
            exclude_fields_always=set(),
            exclude_fields_adj={
                f.CLM_RLT_OCRNC_SGNTR_SK,
                f.CLM_RLT_OCRNC_SGNTR_SQNC_NUM,
                f.CLM_RLT_OCRNC_CD,
                f.CLM_RLT_OCRNC_DT,
                f.CLM_IDR_LD_DT,
                f.CLM_UNIQ_ID,
                f.IDR_INSRT_TS,
                f.IDR_UPDT_TS,
            },
        )
        clm_rlt_ocrnc_sgntr_mbr[f.CLM_RLT_OCRNC_SGNTR_SK] = (
            clm[f.CLM_RLT_OCRNC_SGNTR_SK]
            if clm[f.CLM_RLT_OCRNC_SGNTR_SK] < -1
            else gen_utils.id_gen.numeric_id(field=f.CLM_RLT_OCRNC_SGNTR_SK, start=-2)
        )
        clm_rlt_ocrnc_sgntr_mbr[f.CLM_RLT_OCRNC_SGNTR_SQNC_NUM] = random.choice(
            TARGET_SEQUENCE_NUMBERS
        )
        clm_rlt_ocrnc_sgntr_mbr[f.CLM_RLT_OCRNC_CD] = random.choice(TARGET_RLT_OCRNC_CODES)

        clm_rlt_ocrnc_sgntr_mbr[f.CLM_RLT_OCRNC_DT] = clm[f.CLM_THRU_DT] or "1000-01-01"

        add_meta_timestamps(clm_rlt_ocrnc_sgntr_mbr, clm)

        return clm_rlt_ocrnc_sgntr_mbr
