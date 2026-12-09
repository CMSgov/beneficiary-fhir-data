Logical: DiagnosisComponent
Id: DiagnosisComponent
* ^name = "Diagnosis info"
* ^url = "http://hl7.org/fhir/StructureDefinition/DiagnosisComponent"
* ^status = #draft
* ^type = "DiagnosisComponent"
* . ^label = "Diagnosis Info for IDR. Ignore in DD Generation"
* CLM_VAL_SQNC_NUM 1..1 string "Diagnosis Sequence Number" "A SYSTEM GENERATED SEQUENCE NUMBER FOR A COMBINATION OF CLAIM KEY AND PRODUCT"
* ROW_NUM 1..1 string "Generated Row Number" "This is a non-overlapping number that should be used as the sequence number for a diagnosis on a given claim."
* CLM_DGNS_CD 1..1 string "Claim Diagnosis Code" "Indicates a diagnosis relevant to the service provided or the reason for the service. Sourced from the International Classification of Diseases, Clinical Modification (ICD_DM)."
* CLM_DGNS_PRCDR_ICD_IND 1..1 string "Diagnosis Procedure ICD indicator" "A 1-digit code of 9 or 0 on a medical insurance claim form that tells the payer whether the reported diagnosis codes use the International Classification of Diseases (ICD) ICD-9 system (9) or ICD-10 system (0)."
* CLM_PROD_TYPE_CD 1..1 string "Diagnosis Prod Type Code" "Indicates the type of procedure or diagnosis category."
* CLM_POA_IND 1..1 string "Claim Present on Admission Indicator" "Indicates a condition present at the time the beneficiary was admitted to a general acute care facility. Not applicable to non-diagnostic products."
