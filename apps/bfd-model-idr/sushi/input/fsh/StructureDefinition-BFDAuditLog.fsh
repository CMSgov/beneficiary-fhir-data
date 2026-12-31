Logical: BFDAuditLog
Id: BFDAuditLog
Title: "IDR BFDAuditLog Base. Ignore in DD Generation"
Description: "IDR BFDAuditLog Base. Ignore in DD Generation"
* ^url = "http://hl7.org/fhir/StructureDefinition/BFDAuditLog"
* ^name = "BFDAuditLog"
* ^status = #draft
* ^abstract = false
* ^type = "BFDAuditLog"
* ^baseDefinition = "http://hl7.org/fhir/StructureDefinition/Base"
* . ^label = "IDR BFDAuditLog Base. Ignore in DD Generation"

* matchedBeneSk 1..1 string "Matched Beneficiary FHIR ID" "Beneficiary ID that was searched for during an audit event."
* purposeOfEvent 1..1 string "Purpose of Event" "Indicates the purpose of an audit event."
* timeStamp 1..1 dateTime "Timestamp" "Indicates time and date of an audit event."
* clientIp 1..1 string "Client IP" "IP address from which a request was made."
* clientName 1..1 string "Client Name" "Human-readable name of client application."
* finalDetermination 1..1 string "Final Determination" "The combination that returned a unique match. Includes version + algorithm number."
