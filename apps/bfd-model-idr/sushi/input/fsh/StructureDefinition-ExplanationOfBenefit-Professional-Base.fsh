Logical: ExplanationOfBenefit-Professional-Base
Id: ExplanationOfBenefit-Professional-Base
* ^status = #draft
* ^type = "ExplanationOfBenefit-Professional-Base"
* . ^label = "Explanation of Benefit Institutional Base Resource for IDR. Ignore in DD Generation"
* CLM_MDCR_PRFNL_PRMRY_PYR_AMT 0..1 string "Carrier Primary Payer Paid Amount" "The amount that a non-Medicare entity (e.g., health insurer) paid on behalf of a beneficiary as the primary payer."
* CLM_AUDT_TRL_STUS_CD 0..1 string "Claim Status Code" "Claim Status Code"
* CLM_PRVDR_ACNT_RCVBL_OFST_AMT 0..1 string "Provider Account Receivable Offset Amount" "The amount withheld from payment to a provider to account for past overpayment or a disputed claim."
* CLM_CARR_PMT_DNL_CD 0..1 string "Claim Payment Denial Code" "Indicates why payment to a health insurer was denied."
* CLM_MDCR_PRFNL_PRVDR_ASGNMT_SW 0..1 string "Provider Assignement Indicator" "Indicates whether the provider accepts assignment (agrees to the Medicare-approved amount as payment in full) for the non-institutional claim."
* CLM_CLNCL_TRIL_NUM 0..1 string "Clinical Trial Number" "Identifies all items and services provided to a beneficiary during their participation in a clinical trial."
