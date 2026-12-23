Logical: Bene-MBI
Id: Bene-MBI
* ^url = "http://hl7.org/fhir/StructureDefinition/Bene-MBI"
* ^status = #draft
* ^type = "Bene-MBI"
* . ^label = "IDR MBI Base Resource. Ignore in DD Generation"
* BENE_MBI_ID 1..1 string "Medicare Beneficiary Identifier" "A Medicare Beneficiary Identifier (MBI) is an 11-character alphanumeric code assigned to a beneficiary by Centers for Medicare & Medicaid Services (CMS). The MBI appears on Medicare cards labeled as \"Medicare Number.\" (See also \"Medicare Beneficiary ID\")."
* BENE_MBI_EFCTV_DT 1..1 dateTime "MBI Effective Date" "The date when a Medicare Beneficiary Identifier (MBI) was assigned to a beneficiary."
* BENE_MBI_OBSLT_DT 0..1 dateTime "MBI Obsolete Date" "The date when a Medicare Beneficiary Identifier (MBI) was canceled. Can be due to security issues, or because it was replaced (\"merge cross reference action\")."
