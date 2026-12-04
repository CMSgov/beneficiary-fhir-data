package gov.cms.bfd.server.ng;

import static gov.cms.bfd.server.ng.claim.model.common.ClaimDiagnosisType.ADMITTING;
import static gov.cms.bfd.server.ng.claim.model.common.ClaimDiagnosisType.BASE_DIAGNOSIS_CODE;
import static gov.cms.bfd.server.ng.claim.model.common.ClaimDiagnosisType.DIAGNOSIS_E_CODE;
import static gov.cms.bfd.server.ng.claim.model.common.ClaimDiagnosisType.DIAGNOSIS_R_CODE;
import static gov.cms.bfd.server.ng.claim.model.common.ClaimDiagnosisType.PRINCIPAL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import au.com.origin.snapshots.Expect;
import au.com.origin.snapshots.junit5.SnapshotExtension;
import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.api.Constants;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.interceptor.AdditionalRequestHeadersInterceptor;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IReadTyped;
import ca.uhn.fhir.rest.gclient.UriClientParam;
import ch.qos.logback.classic.spi.ILoggingEvent;
import gov.cms.bfd.server.ng.audit.AuditEventRepository;
import gov.cms.bfd.server.ng.beneficiary.model.Beneficiary;
import gov.cms.bfd.server.ng.claim.EobProfile;
import gov.cms.bfd.server.ng.claim.EobProfileType;
import gov.cms.bfd.server.ng.claim.model.common.BlueButtonSupportingInfoCategory;
import gov.cms.bfd.server.ng.claim.model.common.ClaimFinalAction;
import gov.cms.bfd.server.ng.claim.model.common.MetaSourceSk;
import gov.cms.bfd.server.ng.config.Configuration;
import gov.cms.bfd.server.ng.util.SystemUrls;
import jakarta.persistence.EntityManager;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Money;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

@Import(IntegrationTestConfiguration.class)
@ExtendWith({SnapshotExtension.class})
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class IntegrationTestBase {
  @LocalServerPort protected int port;
  protected Expect expect;
  @Autowired protected EntityManager entityManager;
  @Autowired protected Configuration configuration;
  @Autowired protected DynamoDbClient dynamoDbClient;
  @Autowired protected AuditEventRepository auditEventRepository;

  public static final String INCLUDE_TAX_NUMBERS = "IncludeTaxNumbers";
  protected static final String SOURCE = "_source";
  protected static final String DDPS_SOURCE = "DDPS";

  public static final String OUTCOME = "outcome";
  public static final String OUTCOME_COMPLETE = "complete";
  public static final String OUTCOME_PARTIAL = "partial";
  public static final String OUTCOME_QUEUED = "queued";
  public static final String OUTCOME_ERROR = "error";
  public static final String OUTCOME_PARTIAL_CASE_INSENSITIVE = "PaRtIaL";

  protected static final String HISTORICAL_MERGED_BENE_SK = "848484848";
  protected static final String HISTORICAL_MERGED_BENE_SK2 = "121212121";
  protected static final String CURRENT_MERGED_BENE_SK = "517782585";
  protected static final String HISTORICAL_MERGED_BENE_SK_KILL_CREDIT = "232323232";
  protected static final String HISTORICAL_MERGED_BENE_SK_MULTIPLE_HISTORICAL_MBIS = "617782589";
  protected static final String HISTORICAL_MERGED_MBI_KILL_CREDIT = "2B19C89AA37";
  protected static final String HISTORICAL_MERGED_MBI = "2B19C89AA36";
  protected static final String HISTORICAL_AND_CURRENT_MBI = "2B19C89AA35";
  protected static final String OVERSHARE_MBI = "2B19C89AA38";
  protected static final String OVERSHARE_BENE_SK1 = "617782586";
  protected static final String OVERSHARE_BENE_SK2 = "617782587";

  protected static final String BENE_ID_PART_A_ONLY = "178083966";
  protected static final String BENE_ID_PART_B_ONLY = "365359727";
  protected static final String BENE_ID_PART_C_ONLY = "441149422";
  protected static final String BENE_ID_PART_D_ONLY = "547437476";
  protected static final String BENE_ID_PART_C_AND_D_ONLY_SAME_PROGRAM_TYPE_CODE = "353816020";
  protected static final String BENE_ID_PART_C_AND_D_ONLY_DIFF_PROGRAM_TYPE_CODE = "319785798";
  protected static final String BENE_ID_PART_C_AND_D_ONLY_DIFF_PROGRAM_TYPE_CODE_DIFF_ACTIVE_DATES =
      "657388415";
  protected static final String BENE_ID_DUAL_ONLY = "184043356";
  protected static final String BENE_ID_DUAL_ONLY_EXPIRED = "184043357";
  protected static final String BENE_ID_ALL_PARTS_WITH_XREF = "405764107";
  protected static final String BENE_ID_NO_TP = "451482106";
  protected static final String BENE_ID_EXPIRED_COVERAGE = "421056595";
  protected static final String BENE_ID_FUTURE_COVERAGE = "971050241";
  protected static final String BENE_ID_NON_CURRENT = "181968400";
  protected static final String BENE_ID_NO_COVERAGE = "289169129";
  protected static final String BENE_WITH_PRIOR_AUTH = "794471559";

  protected static final String CLAIM_ID_ADJUDICATED_ICD_9 = "1071939711294";
  protected static final String CLAIM_ID_OCRNC_1 = CLAIM_ID_ADJUDICATED_ICD_9;
  protected static final String CLAIM_ID_ADJUDICATED = "1071939711295";
  protected static final String CLAIM_ID_OCRNC_2 = CLAIM_ID_ADJUDICATED;
  protected static final String CLAIM_ID_PHASE_1 = "1071939711297";
  protected static final String CLAIM_ID_PHASE_2 = "1071939711298";
  protected static final String CLAIM_ID_RX = "5213363418309";
  protected static final String CLAIM_ID_PROFESSIONAL = "3351266481401";
  protected static final String CLAIM_ID_PROFESSIONAL_ORG = "3351266481402";
  protected static final String CLAIM_ID_PROFESSIONAL_MCS = "3351266481403";
  protected static final String CLAIM_ID_RX_ORGANIZATION = "1409088853940";
  protected static final String CLAIM_ID_PROFESSIONAL_NON_LATEST = "3351266481404";
  protected static final String CLAIM_ID_INSTITUTIONAL = "1071939711296";
  protected static final String CLAIM_ID_OCRNC_3 = CLAIM_ID_INSTITUTIONAL;

  protected static final String CLAIM_LINE_NDC_CODE = "00409189001";

  protected static final String DUAL_ONLY_BENE_COVERAGE_STATUS_CODE = "XX";

  private static final String FHIR_JSON = "fhir+json";

  protected String getServerBaseUrl() {
    return "http://localhost:" + port;
  }

  protected String getServerUrl() {
    return getServerBaseUrl() + "/v3/fhir";
  }

  protected IGenericClient getFhirClient() {
    return getFhirClient(FhirContext.forR4Cached());
  }

  protected IGenericClient getFhirClient(FhirContext ctx) {
    return ctx.newRestfulGenericClient(getServerUrl());
  }

  protected Expect expectFhir() {
    return expect.serializer(FHIR_JSON);
  }

  protected List<Patient> getPatientsFromBundle(Bundle patientBundle) {
    return patientBundle.getEntry().stream()
        .map(Bundle.BundleEntryComponent::getResource)
        // We don't check the type here because the types should be homogeneous
        .map(Patient.class::cast)
        .toList();
  }

  protected List<Coverage> getCoverageFromBundle(Bundle coverageBundle) {
    return coverageBundle.getEntry().stream()
        .map(Bundle.BundleEntryComponent::getResource)
        .map(Coverage.class::cast)
        .toList();
  }

  protected List<ExplanationOfBenefit> getEobFromBundle(Bundle eobBundle) {
    return eobBundle.getEntry().stream()
        .map(Bundle.BundleEntryComponent::getResource)
        .map(ExplanationOfBenefit.class::cast)
        .toList();
  }

  protected Beneficiary getBeneficiaryFromBeneSk(String beneSk) {
    return entityManager
        .createQuery("SELECT b FROM Beneficiary b WHERE b.beneSk = :beneSk", Beneficiary.class)
        .setParameter("beneSk", beneSk)
        .getResultList()
        .getFirst();
  }

  // IMPORTANT: since we must treat bene_sk as the primary key of the entity due to other JPA
  // limitations,
  // we can't load multiple beneficiaries with the same bene_sk in the same query.
  // Therefore, we should not provide a way to return multiple benes here.
  protected Beneficiary getBeneficiaryFromBeneSk(String beneSk, int offset) {
    return entityManager
        .createQuery(
            """
        SELECT b FROM Beneficiary b
        WHERE b.beneSk = :beneSk
        ORDER BY b.effectiveTimestamp DESC
         OFFSET :offset ROWS
        """,
            Beneficiary.class)
        .setParameter("beneSk", beneSk)
        .setParameter("offset", offset)
        .getResultList()
        .getFirst();
  }

  protected List<Extension> getExtensionByUrl(DomainResource resource, String url) {
    return resource.getExtension().stream().filter(e -> e.getUrl().equals(url)).toList();
  }

  protected long queryCount(List<ILoggingEvent> events) {
    // SQL queries are logged under the org.hibernate.SQL logger
    // Ignore session variables (queries like "SET xxx")
    return events.stream()
        .filter(
            l ->
                l.getLoggerName().equals("org.hibernate.SQL") && !l.getMessage().startsWith("SET "))
        .count();
  }

  protected void validateCodingsAndSystemUrls(IBaseResource resource) {
    var ctx = FhirContext.forR4Cached();
    var codings = ctx.newTerser().getAllPopulatedChildElementsOfType(resource, Coding.class);
    for (Coding coding : codings) {
      assertTrue(coding.hasSystem());
      assertTrue(coding.hasCode());
      var system = coding.getSystem();
      if (!system.equals(SystemUrls.SYS_CLM_POS_CD)) {
        assertFalse(
            system.contains("_"),
            String.format("Coding System URL contains underscore: system='%s'", system));
      }
    }
  }

  protected void validateDiagnosis(ExplanationOfBenefit eob) {
    // Get all diagnoses, ensure there are not multiple instances of the same
    // diagnosis
    var diagnoses = eob.getDiagnosis();
    var isProfessionalClaim = eob.getType().hasCoding(SystemUrls.HL7_CLAIM_TYPE, "professional");
    for (var diagnosis : diagnoses) {
      assertTrue(diagnosis.hasSequence(), "Diagnosis must have sequence (R4 rule)");
      assertTrue(diagnosis.hasType(), "Diagnosis must have type (C4BB rule)");
      var codings = diagnosis.getType().getFirst().getCoding();
      var typeCodes = codings.stream().map(Coding::getCode).collect(Collectors.toSet());

      if (isProfessionalClaim) {
        var hasValidTypes =
            typeCodes.stream()
                .allMatch(type -> type.equals("principal") || type.equals("secondary"));
        assertTrue(
            hasValidTypes,
            "Professional diagnoses must be of the following types only: principal or secondary");
      } else {
        var institutionalDiagnosisTypes =
            Set.of(
                PRINCIPAL.getFhirCode(),
                ADMITTING.getFhirCode(),
                DIAGNOSIS_E_CODE.getFhirCode(),
                DIAGNOSIS_R_CODE.getFhirCode(),
                BASE_DIAGNOSIS_CODE.getFhirCode());
        var hasValidTypes = typeCodes.stream().allMatch(institutionalDiagnosisTypes::contains);
        assertTrue(
            hasValidTypes,
            "Institutional diagnoses must be of the following types only: principal, admitting, "
                + "externalcauseofinjury, other, or patientreasonforvisit");
        if (diagnosis.hasOnAdmission()) {
          assertTrue(
              typeCodes.contains("other"),
              "POA indicator should only be present on D-type diagnoses");
        }
        if (typeCodes.contains(PRINCIPAL.getFhirCode())
            || typeCodes.contains(ADMITTING.getFhirCode())
            || typeCodes.contains(DIAGNOSIS_E_CODE.getFhirCode())
            || typeCodes.contains(DIAGNOSIS_R_CODE.getFhirCode())) {
          assertFalse(diagnosis.hasOnAdmission(), "PEAR diagnoses should not have POA indicator");
        }
      }
    }
  }

  protected void validateFinancialPrecision(IBaseResource resource) {
    var ctx = FhirContext.forR4Cached();
    var monies = ctx.newTerser().getAllPopulatedChildElementsOfType(resource, Money.class);
    for (Money money : monies) {
      assertTrue(money.hasValue());
      var value = money.getValue();
      var scale = value.scale();
      assertTrue(scale <= 2);
    }
  }

  protected void validateOcrnc(ExplanationOfBenefit eob, Map<String, Date> args) {
    Predicate<ExplanationOfBenefit.SupportingInformationComponent> isNcvrdFromOrThru =
        si ->
            si.getCategory()
                    .getCodingFirstRep()
                    .getCode()
                    .equalsIgnoreCase(BlueButtonSupportingInfoCategory.CLM_NCVRD_FROM_DT.name())
                || si.getCategory()
                    .getCodingFirstRep()
                    .getCode()
                    .equalsIgnoreCase(BlueButtonSupportingInfoCategory.CLM_NCVRD_THRU_DT.name());
    eob.getSupportingInfo().stream()
        .filter(isNcvrdFromOrThru)
        .forEach(
            si -> {
              for (var item : args.entrySet()) {
                if (si.getCategory()
                    .getCodingFirstRep()
                    .getCode()
                    .equalsIgnoreCase(item.getKey())) {
                  assertEquals(item.getValue(), si.getTimingDateType().getValue());
                }
              }
            });
  }

  public record PatientMatchTestAuditRecord(
      Long matchedBeneSk,
      Integer scenarioIndex,
      String clientId,
      String clientName,
      String clientIp,
      String timestamp,
      String partnerName) {}

  protected List<PatientMatchTestAuditRecord> getAuditRecordFromDynamo(
      Long beneSk, String testClientId) {
    var tableName = configuration.getPatientMatchAuditTableName();
    var request =
        QueryRequest.builder()
            .tableName(tableName)
            .keyConditionExpression("matchedBeneSk = :beneSk")
            .expressionAttributeValues(
                Map.of(":beneSk", AttributeValue.builder().n(beneSk.toString()).build()))
            .scanIndexForward(false)
            .build();

    var response = dynamoDbClient.query(request);
    return response.items().stream()
        .filter(item -> testClientId.equals(item.get("clientId").s()))
        .map(
            item -> {
              var matchedBeneSk = Long.parseLong(item.get("matchedBeneSk").n());
              var successfulCombination = Integer.parseInt(item.get("finalDetermination").s());
              var clientId = item.get("clientId").s();
              var clientName = item.get("clientName").s();
              var clientIP = item.get("clientIp").s();
              var timestamp = item.get("timestamp").s();
              var partnerName = item.get("partnerAppName").s();
              return new PatientMatchTestAuditRecord(
                  matchedBeneSk,
                  successfulCombination,
                  clientId,
                  clientName,
                  clientIP,
                  timestamp,
                  partnerName);
            })
        .toList();
  }

  protected void validateCareTeamProviderTypes(ExplanationOfBenefit eob) {
    if (eob.hasCareTeam()) {
      var isProfessional =
          eob.getType().getCoding().stream()
              .anyMatch(
                  c ->
                      "http://terminology.hl7.org/CodeSystem/claim-type".equals(c.getSystem())
                          && "professional".equals(c.getCode()));
      var expectedReferenceTypes = Set.of("Practitioner", "Organization");

      eob.getCareTeam().stream()
          .filter(ctc -> ctc.hasProvider() && (!isProfessional || ctc.hasQualification()))
          .forEach(
              ctc -> {
                var providerReference = ctc.getProvider();
                assertTrue(
                    providerReference.hasType(), "Careteam provider reference must have type set");
                assertTrue(expectedReferenceTypes.contains(providerReference.getType()));
              });
    }
  }

  protected static Coding tag(String system, String code) {
    return new Coding(system, code, null);
  }

  protected static Coding systemType(MetaSourceSk metaSourceSk) {
    return tag(SystemUrls.BLUE_BUTTON_SYSTEM_TYPE, metaSourceSk.getSystemType());
  }

  protected static Coding finalAction(ClaimFinalAction finalAction) {
    return tag(SystemUrls.BLUE_BUTTON_FINAL_ACTION_STATUS, finalAction.getFinalAction());
  }

  protected static ICriterion<?> profiles(String... urls) {
    return new UriClientParam(Constants.PARAM_PROFILE).matches().values(urls);
  }

  protected static ICriterion<?> profiles(List<String> urls) {
    return profiles(urls.toArray(String[]::new));
  }

  protected static List<String> canonicalUrls(EobProfileType tier) {
    return Arrays.stream(EobProfile.values())
        .filter(profile -> profile.getProfileType() == tier)
        .map(EobProfile::getCanonicalUrl)
        .toList();
  }

  public IReadTyped<ExplanationOfBenefit> eobReadWithIncludeTaxNumbersHeader(String headerValue) {
    final var fhirClient = getFhirClient();
    final var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(INCLUDE_TAX_NUMBERS, headerValue);
    fhirClient.registerInterceptor(headersInterceptor);

    return fhirClient.read().resource(ExplanationOfBenefit.class);
  }

  public boolean hasTaxNumberExtension(ExplanationOfBenefit eob) {
    return eob.getItem().stream()
        .flatMap(item -> item.getExtension().stream())
        .anyMatch(
            extension -> SystemUrls.EXT_CLM_RNDRG_PRVDR_TAX_NUM_URL.equals(extension.getUrl()));
  }

  public IQuery<Bundle> searchBundleWithIncludeTaxNumbersHeader(String headerValue) {
    final var fhirClient = getFhirClient();
    final var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(INCLUDE_TAX_NUMBERS, headerValue);
    fhirClient.registerInterceptor(headersInterceptor);

    return fhirClient.search().forResource(ExplanationOfBenefit.class).returnBundle(Bundle.class);
  }

  protected AuditEventRepository getAuditEventRepository() {
    return auditEventRepository;
  }

  protected boolean hasClaimLineNdcCoding(ExplanationOfBenefit eob) {
    return eob.getItem().stream()
        .flatMap(item -> item.getDetail().stream())
        .flatMap(detail -> detail.getProductOrService().getCoding().stream())
        .anyMatch(this::isClaimLineNdcCoding);
  }

  protected boolean hasPriorAuth(Bundle bundle) {
    return getEobFromBundle(bundle).stream()
        .anyMatch(eob -> eob.getMeta().hasProfile(SystemUrls.PROFILE_PRIOR_AUTH));
  }

  private boolean isClaimLineNdcCoding(Coding coding) {
    return SystemUrls.NDC.equals(coding.getSystem())
        && CLAIM_LINE_NDC_CODE.equals(coding.getCode());
  }
}
