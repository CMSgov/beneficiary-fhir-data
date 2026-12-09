Logical: ProcedureComponent
Id: ProcedureComponent
* ^name = "Procedure info"
* ^status = #draft
* ^type = "ProcedureComponent"
* . ^label = "Procedure Info for IDR. Ignore in DD Generation"
* CLM_VAL_SQNC_NUM 1..1 string "Procedure Sequence Number" "A system generated sequence number for a combination of claim key and product."
* CLM_PRCDR_PRFRM_DT 1..1 string "Procedure Performed Date" "The date on which the principal or other procedure was performed."
* CLM_PRCDR_CD 1..1 string "Claim Procedure Code" "Indicates the principal or other procedure performed during the period covered by the institutional claim."
* CLM_DGNS_PRCDR_ICD_IND 1..1 string "Diagnosis Procedure ICD indicator" "A 1-digit code of 9 or 0 on a medical insurance claim form that tells the payer whether the reported diagnosis codes use the International Classification of Diseases (ICD) ICD-9 system (9) or ICD-10 system (0)."
