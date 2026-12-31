Extension: PR_REASON_CODE_1
Title: "Claim Adjustment Reason Code 1"
Description: "Reason code associated with a prior authorization decision."
Id: PR-REASON-CODE-1
* ^url = "https://bluebutton.cms.gov/fhir/StructureDefinition/PR-REASON-CODE-1"
* ^context[+].type = #element
* ^context[=].expression = "ExplanationOfBenefit.item"
* . 0..1
* value[x] only Coding
* value[x] 1..1
* valueCoding.code 1..1
