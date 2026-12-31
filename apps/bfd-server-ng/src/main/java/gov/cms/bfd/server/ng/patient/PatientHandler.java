package gov.cms.bfd.server.ng.patient;

import static gov.cms.bfd.server.ng.util.LoggerConstants.*;

import gov.cms.bfd.server.ng.beneficiary.BeneficiaryRepository;
import gov.cms.bfd.server.ng.beneficiary.model.Beneficiary;
import gov.cms.bfd.server.ng.beneficiary.model.OrganizationFactory;
import gov.cms.bfd.server.ng.beneficiary.model.PatientMatch;
import gov.cms.bfd.server.ng.beneficiary.model.PatientMatchAuditRecord;
import gov.cms.bfd.server.ng.coverage.CoverageRepository;
import gov.cms.bfd.server.ng.input.CoverageCompositeId;
import gov.cms.bfd.server.ng.input.CoveragePart;
import gov.cms.bfd.server.ng.input.CoverageSearchCriteria;
import gov.cms.bfd.server.ng.input.DateTimeRange;
import gov.cms.bfd.server.ng.loadprogress.LoadProgressRepository;
import gov.cms.bfd.server.ng.log.AuditLogger;
import gov.cms.bfd.server.ng.model.ProfileType;
import gov.cms.bfd.server.ng.util.FhirUtil;
import gov.cms.bfd.server.ng.util.SystemUrls;
import io.micrometer.core.annotation.Timed;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.IdType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Meta;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * Handler methods for the Patient resource. This is called after the FHIR inputs from the resource
 * provider are converted into input types that are easier to work with.
 */
@Component
@RequiredArgsConstructor
public class PatientHandler {
  private final BeneficiaryRepository beneficiaryRepository;
  private final LoadProgressRepository loadProgressRepository;
  private final CoverageRepository coverageRepository;
  private final AuditLogger auditLogger;

  /**
   * Returns a {@link Patient} by their {@link IdType}.
   *
   * @param fhirId FHIR ID
   * @return patient
   */
  public Optional<Patient> find(final Long fhirId) {
    var beneficiary = beneficiaryRepository.findById(fhirId, new DateTimeRange());
    return beneficiary.map(this::toFhir);
  }

  /**
   * Searches for a Patient by ID.
   *
   * @param fhirId FHIR ID
   * @param lastUpdated last updated datetime
   * @return bundle
   */
  public Bundle searchByLogicalId(final Long fhirId, final DateTimeRange lastUpdated) {
    var beneficiary = beneficiaryRepository.findById(fhirId, lastUpdated);

    return FhirUtil.bundleOrDefault(
        beneficiary.map(this::toFhir), loadProgressRepository::lastUpdated);
  }

  /**
   * Searches for a Patient by identifier.
   *
   * @param identifier identifier
   * @param lastUpdated last updated datetime
   * @return bundle
   */
  public Bundle searchByIdentifier(final String identifier, final DateTimeRange lastUpdated) {
    var xrefBeneSk = beneficiaryRepository.getXrefSkFromMbi(identifier);
    var beneficiary = xrefBeneSk.flatMap(x -> beneficiaryRepository.findById(x, lastUpdated));

    return FhirUtil.bundleOrDefault(
        beneficiary.map(this::toFhir), loadProgressRepository::lastUpdated);
  }

  /**
   * Attempts to match a beneficiary based on the patient input.
   *
   * @param patientMatch match request
   * @return bundle
   */
  @Timed("application.patient.handler.match_patient")
  public Bundle matchPatient(Optional<PatientMatch> patientMatch) {
    if (patientMatch.isEmpty()) {
      return patientMatchBundle(new ArrayList<>());
    }
    var results = beneficiaryRepository.searchPatientMatch(patientMatch.get());
    var clientIp = MDC.get(logKey(MDC_PREFIX, CLIENT_IP_KEY));
    var clientName = MDC.get(logKey(MDC_PREFIX, CLIENT_NAME_KEY));
    var clientId = MDC.get(logKey(MDC_PREFIX, CLIENT_ID_KEY));
    var certAlias = MDC.get(logKey(MDC_PREFIX, CERTIFICATE_ALIAS));
    var requestId = MDC.get(logKey(MDC_PREFIX, REQUEST_ID_KEY));
    for (var result : results.results()) {
      var auditRecord =
          new PatientMatchAuditRecord(
              clientIp,
              clientName,
              clientId,
              Instant.now(),
              result.combinations(),
              result.finalDetermination(),
              certAlias,
              requestId,
              results.results().size());
      auditLogger.log(auditRecord);
    }

    return patientMatchBundle(results.beneficiaries());
  }

  /**
   * Searches for all Coverage resources associated with a given beneficiary SK for C4DIC (insurance
   * card).
   *
   * @param beneSk The beneficiary surrogate key.
   * @param benefitDate date used to determine Coverage status.
   * @return A Bundle of Coverage resources.
   */
  @Timed("application.patient.handler.search_by_beneficiary_C4DIC")
  public Bundle searchByBeneficiaryC4DIC(Long beneSk, LocalDate benefitDate) {

    var beneficiaryOpt =
        coverageRepository
            .searchBeneficiaryWithCoverage(
                new CoverageSearchCriteria(beneSk, new DateTimeRange(), Optional.empty()))
            .filter(b -> !b.isMergedBeneficiary());
    if (beneficiaryOpt.isEmpty()) {
      return FhirUtil.bundleOrDefault(Stream.of(), loadProgressRepository::lastUpdated);
    }

    var beneficiary = beneficiaryOpt.get();
    var patient = beneficiary.toFhirPatient(ProfileType.C4DIC);

    // Two more organization may be needed, once mappings for Part C and D are added.
    var cmsOrg =
        OrganizationFactory.createCmsOrganization(
            UUID.randomUUID().toString(), SystemUrls.PROFILE_C4DIC_ORGANIZATION);

    var coverages =
        Arrays.stream(CoveragePart.values())
            .map(
                c ->
                    beneficiary.toFhirCoverageIfPresentC4DIC(
                        new CoverageCompositeId(c, beneficiary.getBeneSk()),
                        cmsOrg.getId(),
                        benefitDate))
            .flatMap(Optional::stream);

    var resources = Stream.concat(Stream.of(patient, cmsOrg), coverages);
    return FhirUtil.bundleWithFullUrls(resources, loadProgressRepository::lastUpdated);
  }

  private Patient toFhir(Beneficiary beneficiary) {
    var identities = beneficiaryRepository.getValidBeneficiaryIdentities(beneficiary.getXrefSk());
    var patient = beneficiary.toFhirPatient(ProfileType.C4BB);

    for (var id : identities) {
      // check for merged bene and if mbi identifier has already been added to the patient
      if (!beneficiary.isMergedBeneficiary()
          && patient.getIdentifier().stream()
              .noneMatch(identifier -> identifier.getValue().equals(id.getId().getMbi()))) {
        patient.addIdentifier(id.toFhirIdentifier());
      }

      id.toFhirLink(Long.parseLong(patient.getId()))
          .filter(generatedLink -> !isDuplicateLink(patient, generatedLink))
          .ifPresent(patient::addLink);
    }

    return patient;
  }

  private boolean isDuplicateLink(Patient patient, Patient.PatientLinkComponent newLink) {
    return patient.getLink().stream()
        .anyMatch(
            existingLink ->
                existingLink.getType() == newLink.getType()
                    && existingLink
                        .getOther()
                        .getReference()
                        .equals(newLink.getOther().getReference()));
  }

  private Bundle patientMatchBundle(List<Beneficiary> beneficiaries) {
    var bundle = new Bundle();
    bundle.setId("IDI-Match");
    bundle.setMeta(new Meta().addProfile(SystemUrls.PROFILE_IDENTITY_MATCHING));
    bundle.setIdentifier(new Identifier().setAssigner(new Reference().setDisplay("CMS")));
    bundle.setType(Bundle.BundleType.SEARCHSET);
    var cmsOrg = new Organization();
    cmsOrg.setId("cms-org").setMeta(new Meta().addProfile(SystemUrls.PROFILE_US_CORE_ORGANIZATION));
    cmsOrg
        .setActive(true)
        .addType(
            new CodeableConcept(
                new Coding()
                    .setSystem(SystemUrls.HL7_ORGANIZATION_TYPE)
                    .setCode("pay")
                    .setDisplay("Payer")));
    cmsOrg.setName("CMS");

    var bundleEntry =
        new Bundle.BundleEntryComponent().setFullUrl(SystemUrls.CMS_GOV).setResource(cmsOrg);
    bundleEntry.setSearch(
        new Bundle.BundleEntrySearchComponent().setMode(Bundle.SearchEntryMode.MATCH));
    bundle.addEntry(bundleEntry);

    for (var beneficiary : beneficiaries) {
      bundle.addEntry(
          new Bundle.BundleEntryComponent()
              .setResource(toFhir(beneficiary))
              .setFullUrl("urn:uuid:" + UUID.randomUUID())
              .setSearch(
                  new Bundle.BundleEntrySearchComponent().setMode(Bundle.SearchEntryMode.MATCH)));
    }

    return bundle;
  }
}
