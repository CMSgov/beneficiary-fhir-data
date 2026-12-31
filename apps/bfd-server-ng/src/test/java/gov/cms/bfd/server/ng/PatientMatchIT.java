package gov.cms.bfd.server.ng;

import static gov.cms.bfd.server.ng.util.LoggerConstants.*;
import static org.junit.jupiter.api.Assertions.*;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.api.SearchStyleEnum;
import ca.uhn.fhir.rest.client.interceptor.AdditionalRequestHeadersInterceptor;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.TokenClientParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import ca.uhn.fhir.util.ParametersUtil;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.google.common.base.CharMatcher;
import gov.cms.bfd.server.ng.audit.AuditEventBase;
import gov.cms.bfd.server.ng.audit.AuditEventId;
import gov.cms.bfd.server.ng.beneficiary.model.Beneficiary;
import gov.cms.bfd.server.ng.log.LogStreamAuditLogger;
import gov.cms.bfd.server.ng.util.CertificateUtil;
import gov.cms.bfd.server.ng.util.DateUtil;
import gov.cms.bfd.server.ng.util.SystemUrls;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hl7.fhir.r4.model.*;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.model.*;

// Tells JUnit to re-use the same test instance per class
// This is fine because we do not (and should not) have tests that rely on shared static state
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PatientMatchIT extends IntegrationTestBase {
  private ListAppender<ILoggingEvent> logAppender;

  private Bundle searchBundle(Patient patient) {
    var ctx = FhirContext.forR4();
    var params = ParametersUtil.newInstance(ctx);
    ParametersUtil.addParameterToParameters(ctx, params, "IDIPatient", patient);
    var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(CertificateUtil.LEAF_CERT_HEADER, "good_cert");
    var fhirClient = getFhirClient(ctx);
    fhirClient.registerInterceptor(headersInterceptor);
    var res =
        fhirClient
            .operation()
            .onType(Patient.class)
            .named("idi-match")
            .withParameters(params)
            .withAdditionalHeader(CLIENT_IP_HEADER, "127.0.0.1")
            .withAdditionalHeader(CLIENT_NAME_HEADER, "test-client")
            .withAdditionalHeader(CLIENT_ID_HEADER, "client-123")
            .returnResourceType(Bundle.class)
            .execute();
    // Organization should always be the first entry in the bundle
    assertEquals(
        ResourceType.Organization, res.getEntry().getFirst().getResource().getResourceType());

    return res;
  }

  private Patient buildRequest(
      Optional<String> firstName,
      Optional<String> lastName,
      Optional<Date> birthDate,
      List<Address> addresses,
      Optional<String> mbi,
      Optional<String> ssnLastFour) {
    var patient = new Patient();
    var name = new HumanName();
    firstName.ifPresent(name::addGiven);
    lastName.ifPresent(name::setFamily);
    patient.setName(List.of(name));
    birthDate.ifPresent(patient::setBirthDate);
    addresses.forEach(patient::addAddress);
    mbi.ifPresent(
        m -> patient.addIdentifier(new Identifier().setSystem(SystemUrls.CMS_MBI).setValue(m)));
    ssnLastFour.ifPresent(
        s -> patient.addIdentifier(new Identifier().setSystem(SystemUrls.US_SSN).setValue(s)));

    return patient;
  }

  @Test
  void emptyRequestReturnsEmptyBundle() {
    var res = searchBundle(new Patient());
    assertEquals(1, res.getEntry().size());
  }

  @Test
  void patientMatchSnapshot() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    var bundle = searchBundle(patient);
    expectFhir().toMatchSnapshot(bundle);
  }

  private Stream<Arguments> verifyPatientMatch() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var testBeneWithSpaces = TestBene.fromBene(getBeneficiaryFromBeneSk("-18976899"));
    // precondition - should have whitespace in the name
    assertTrue(testBeneWithSpaces.bene.getBeneficiaryName().getFirstName().contains(" "));

    var duplicateBene1 = TestBene.fromBene(getBeneficiaryFromBeneSk("-591866793"));
    var duplicateBene2 = TestBene.fromBene(getBeneficiaryFromBeneSk("-591866794"));
    // precondition - these two should have the same info but different xref sks
    assertNotEquals(duplicateBene1.bene.getXrefSk(), duplicateBene2.bene.getXrefSk());
    assertEquals(
        duplicateBene1.bene.getBeneficiaryName(), duplicateBene2.bene.getBeneficiaryName());
    assertEquals(duplicateBene1.bene.getBirthDate(), duplicateBene2.bene.getBirthDate());
    assertEquals(
        duplicateBene1.bene.getSsnLastFourDigits(), duplicateBene2.bene.getSsnLastFourDigits());

    var historicalBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-415220062", 1));
    var currentBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-415220062", 0));

    // precondition - same bene, different addresses
    assertEquals(historicalBene.bene.getBeneSk(), currentBene.bene.getBeneSk());
    assertNotEquals(historicalBene.bene.getAddress(), currentBene.bene.getAddress());

    var beneWithDiacritics = TestBene.fromBene(getBeneficiaryFromBeneSk("-614916732"));
    // precondition - first and last name should contain diacritics
    assertFalse(CharMatcher.ascii().matchesAllOf(beneWithDiacritics.firstName));
    assertFalse(CharMatcher.ascii().matchesAllOf(beneWithDiacritics.lastName));

    var xrefBeneOld = TestBene.fromBene(getBeneficiaryFromBeneSk("-752271050"));
    var xrefBeneCurrent = TestBene.fromBene(getBeneficiaryFromBeneSk("-408071088"));
    // precondition - xrefBeneOld should be xrefed to xrefBeneCurrent
    assertEquals(xrefBeneOld.bene.getXrefSk(), xrefBeneCurrent.bene.getXrefSk());
    assertNotEquals(xrefBeneOld.bene.getBeneSk(), xrefBeneCurrent.bene.getXrefSk());
    assertEquals(xrefBeneOld.bene.getXrefSk(), xrefBeneCurrent.bene.getBeneSk());
    assertNotEquals(
        xrefBeneOld.bene.getIdentifier().getMbi(), xrefBeneCurrent.bene.getIdentifier().getMbi());
    return Stream.of(
        Arguments.of(
            "Scenario 1 - first name, last name, DOB, address",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 1 - name with spaces",
            testBeneWithSpaces.bene,
            Optional.of(testBeneWithSpaces.firstName.replace(" ", "")),
            Optional.of(testBeneWithSpaces.lastName),
            Optional.of(testBeneWithSpaces.birthDate),
            List.of(testBeneWithSpaces.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 1 - invalid/should fail",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(
                new Address()
                    .addLine("3728 Broadway Avenue J")
                    .setCity(testBene.address.getCity())
                    .setState(testBene.address.getState())
                    .setPostalCode(testBene.address.getPostalCode())),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false),
        Arguments.of(
            "Scenario 1 - duplicate bene should return results",
            duplicateBene1.bene,
            Optional.of(duplicateBene1.firstName),
            Optional.of(duplicateBene1.lastName),
            Optional.of(duplicateBene1.birthDate),
            List.of(duplicateBene1.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            true),
        Arguments.of(
            "Scenario 1 - historical address should not match",
            historicalBene.bene,
            Optional.of(historicalBene.firstName),
            Optional.of(historicalBene.lastName),
            Optional.of(historicalBene.birthDate),
            List.of(historicalBene.address),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false),
        Arguments.of(
            "Scenario 1 - current address should match",
            currentBene.bene,
            Optional.of(currentBene.firstName),
            Optional.of(currentBene.lastName),
            Optional.of(currentBene.birthDate),
            List.of(currentBene.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 1 - current and historical address should match",
            currentBene.bene,
            Optional.of(currentBene.firstName),
            Optional.of(currentBene.lastName),
            Optional.of(currentBene.birthDate),
            List.of(currentBene.address, historicalBene.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 1 - current and historical address should match (reverse order)",
            currentBene.bene,
            Optional.of(currentBene.firstName),
            Optional.of(currentBene.lastName),
            Optional.of(currentBene.birthDate),
            List.of(historicalBene.address, currentBene.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 1 - xref",
            xrefBeneOld.bene,
            Optional.of(xrefBeneOld.firstName),
            Optional.of(xrefBeneOld.lastName),
            Optional.of(xrefBeneOld.birthDate),
            List.of(xrefBeneOld.address),
            Optional.empty(),
            Optional.empty(),
            Optional.of(1),
            false),
        Arguments.of(
            "Scenario 4 - first name, last name, DOB, SSN last 4",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(),
            Optional.empty(),
            Optional.of(testBene.ssnLastFour),
            Optional.of(4),
            false),
        Arguments.of(
            "Scenario 4 - duplicate bene should return results",
            duplicateBene1.bene,
            Optional.of(duplicateBene1.firstName),
            Optional.of(duplicateBene1.lastName),
            Optional.of(duplicateBene1.birthDate),
            List.of(),
            Optional.empty(),
            Optional.of(duplicateBene1.ssnLastFour),
            Optional.of(4),
            true),
        Arguments.of(
            "Scenario 4 - invalid/should fail",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(),
            Optional.empty(),
            Optional.of("fakeSsn"),
            Optional.empty(),
            false),
        Arguments.of(
            "Scenario 4 - name with diacritics",
            beneWithDiacritics.bene,
            Optional.of(beneWithDiacritics.firstName),
            Optional.of(beneWithDiacritics.lastName),
            Optional.of(beneWithDiacritics.birthDate),
            List.of(),
            Optional.empty(),
            Optional.of(beneWithDiacritics.ssnLastFour),
            Optional.empty(),
            false),
        Arguments.of(
            "Scenario 4 - xref",
            xrefBeneOld.bene,
            Optional.of(xrefBeneOld.firstName),
            Optional.of(xrefBeneOld.lastName),
            Optional.of(xrefBeneOld.birthDate),
            List.of(),
            Optional.empty(),
            Optional.of(xrefBeneOld.ssnLastFour),
            Optional.of(4),
            false),
        Arguments.of(
            " Scenario 1 failure, scenario 4 success",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(new Address().addLine("fake")),
            Optional.empty(),
            Optional.of(testBene.ssnLastFour),
            Optional.of(4),
            false),
        // Note: it's impossible for this to produce two beneficiaries with different xrefs
        // because we already protect against MBIs incorrectly attributed to multiple benes
        Arguments.of(
            "Scenario 8 - first name, DOB, MBI",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.empty(),
            Optional.of(testBene.birthDate),
            List.of(),
            Optional.of(testBene.mbi),
            Optional.empty(),
            Optional.of(8),
            false),
        Arguments.of(
            " Scenario 8 - invalid/should fail",
            testBene.bene,
            Optional.of(testBene.firstName),
            Optional.empty(),
            Optional.of(testBene.birthDate),
            List.of(),
            Optional.of("wrongMbi"),
            Optional.empty(),
            Optional.empty(),
            false),
        Arguments.of(
            "Scenario 1/4 fail, scenario 8 success",
            duplicateBene1.bene,
            Optional.of(duplicateBene1.firstName),
            Optional.of(duplicateBene1.lastName),
            Optional.of(duplicateBene1.birthDate),
            List.of(duplicateBene1.address),
            Optional.of(duplicateBene1.mbi),
            Optional.of(duplicateBene1.ssnLastFour),
            Optional.of(8),
            false),
        Arguments.of(
            "Scenario 8 - xref",
            xrefBeneOld.bene,
            Optional.of(xrefBeneOld.firstName),
            Optional.empty(),
            Optional.of(xrefBeneOld.birthDate),
            List.of(),
            Optional.of(xrefBeneOld.mbi),
            Optional.empty(),
            Optional.of(8),
            false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource
  void verifyPatientMatch(
      String testName,
      Beneficiary beneficiary,
      Optional<String> firstName,
      Optional<String> lastName,
      Optional<Date> birthDate,
      List<Address> addresses,
      Optional<String> mbi,
      Optional<String> ssnLastFour,
      Optional<Integer> expectedMatchNumber,
      boolean duplicate) {
    var patient = buildRequest(firstName, lastName, birthDate, addresses, mbi, ssnLastFour);
    var bundle = searchBundle(patient);
    if (duplicate) {
      // Ensure we got more than one match to test the scenario
      assertEquals(expectedMatchNumber.isPresent() ? 3 : 1, bundle.getEntry().size());
    } else {
      assertEquals(expectedMatchNumber.isPresent() ? 2 : 1, bundle.getEntry().size());
    }
    if (expectedMatchNumber.isEmpty()) {
      return;
    }
    var entry =
        bundle.getEntry().stream()
            .filter(b -> !SystemUrls.CMS_GOV.equals(b.getFullUrl()))
            .findFirst()
            .get();
    var patientResult = (Patient) entry.getResource();

    var replaceCount =
        patientResult.getLink().stream()
            .filter(l -> l.getType() == Patient.LinkType.REPLACEDBY)
            .count();
    // xref benes won't have bene information supplied
    if (replaceCount == 1) {
      return;
    }
    var name = patientResult.getName().stream().findFirst().get();
    var expectedName = beneficiary.getBeneficiaryName();
    assertEquals(expectedName.getFirstName(), name.getGiven().getFirst().toString());
    assertEquals(expectedName.getLastName(), name.getFamily());

    assertEquals(DateUtil.toDate(beneficiary.getBirthDate()), patientResult.getBirthDate());
    var inputMbi = beneficiary.getIdentifier().getMbi();
    if (duplicate) {
      // Ensure the test patient mbi we used made it back in one of the matches
      var entry2 =
          bundle.getEntry().stream()
              .filter(b -> !SystemUrls.CMS_GOV.equals(b.getFullUrl()))
              .toList()
              .get(1);
      var patientResult2 = (Patient) entry2.getResource();
      assert (patientResult.getIdentifier().stream()
                  .filter(
                      i ->
                          i.getSystem().equals(SystemUrls.CMS_MBI) && i.getValue().equals(inputMbi))
                  .count()
              == 1
          || patientResult2.getIdentifier().stream()
                  .filter(
                      i ->
                          i.getSystem().equals(SystemUrls.CMS_MBI) && i.getValue().equals(inputMbi))
                  .count()
              == 1);
    } else {
      assert (patientResult.getIdentifier().stream()
              .filter(
                  i -> i.getSystem().equals(SystemUrls.CMS_MBI) && i.getValue().equals(inputMbi))
              .count()
          == 1);
    }
  }

  private record TestBene(
      String firstName,
      String lastName,
      Address address,
      Date birthDate,
      String mbi,
      String ssnLastFour,
      Beneficiary bene) {
    private static TestBene fromBene(Beneficiary testBene) {
      var firstName = testBene.getBeneficiaryName().getFirstName();
      var lastName = testBene.getBeneficiaryName().getLastName();
      var birthDate = DateUtil.toDate(testBene.getBirthDate());
      var addressIn = testBene.getAddress();
      var combinedLines =
          Stream.of(addressIn.getAddressLine1(), addressIn.getAddressLine2())
              .flatMap(Optional::stream)
              .map(TestBene::normalizeAddress)
              .collect(Collectors.joining(" "));
      var address =
          new Address()
              .addLine(combinedLines)
              .setCity(addressIn.getCity().get())
              .setState(addressIn.getStateCode().get())
              .setPostalCode(addressIn.getZipCode().get());
      var ssnLastFour = testBene.getSsnLastFourDigits();
      var mbi = testBene.getIdentifier().getMbi();
      return new TestBene(firstName, lastName, address, birthDate, mbi, ssnLastFour, testBene);
    }

    private static String normalizeAddress(String address) {
      return address.replace("Avenue", "Ave");
    }
  }

  private Bundle searchBundleWithUniqueClientIds(Patient patient, String clientId) {
    var ctx = FhirContext.forR4();
    var params = ParametersUtil.newInstance(ctx);
    ParametersUtil.addParameterToParameters(ctx, params, "IDIPatient", patient);
    var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(CertificateUtil.LEAF_CERT_HEADER, "good_cert");
    var fhirClient = getFhirClient(ctx);
    fhirClient.registerInterceptor(headersInterceptor);
    var res =
        fhirClient
            .operation()
            .onType(Patient.class)
            .named("idi-match")
            .withParameters(params)
            .withAdditionalHeader(CLIENT_IP_HEADER, "127.0.0.1")
            .withAdditionalHeader(CLIENT_NAME_HEADER, "test-client")
            .withAdditionalHeader(CLIENT_ID_HEADER, clientId)
            .returnResourceType(Bundle.class)
            .execute();
    // Organization should always be the first entry in the bundle
    assertEquals(
        ResourceType.Organization, res.getEntry().getFirst().getResource().getResourceType());

    return res;
  }

  @ParameterizedTest(name = "{0} - audit log")
  @MethodSource("verifyPatientMatch")
  void verifyAuditLog(
      String testName,
      Beneficiary beneficiary,
      Optional<String> firstName,
      Optional<String> lastName,
      Optional<Date> birthDate,
      List<Address> addresses,
      Optional<String> mbi,
      Optional<String> ssnLastFour,
      Optional<Integer> expectedMatchNumber) {
    var patient = buildRequest(firstName, lastName, birthDate, addresses, mbi, ssnLastFour);
    var testClientId = UUID.randomUUID().toString();
    var bundle = searchBundleWithUniqueClientIds(patient, testClientId);
    var beneSk = beneficiary.getBeneSk();

    if (expectedMatchNumber.isPresent()) {
      var entry =
          bundle.getEntry().stream()
              .filter(b -> !SystemUrls.CMS_GOV.equals(b.getFullUrl()))
              .findFirst()
              .get();
      var patientResult = (Patient) entry.getResource();
      beneSk = Long.parseLong(patientResult.getIdElement().getIdPart());
    }

    var auditRecords = getAuditRecordFromDynamo(beneSk, testClientId);
    var log =
        logAppender.list.stream()
            .filter(
                event -> {
                  var clientIdMatch =
                      testClientId.equals(
                          event.getMDCPropertyMap().get(logKey(MDC_PREFIX, CLIENT_ID_KEY)));
                  var containsPatientMatchRequestMsg =
                      event.getFormattedMessage().contains(PATIENT_MATCH_REQUESTED);
                  return clientIdMatch && containsPatientMatchRequestMsg;
                })
            .findFirst();

    if (expectedMatchNumber.isPresent()) {
      auditRecords.stream()
          .filter(r -> Objects.equals(r.scenarioIndex(), expectedMatchNumber.get()))
          .findFirst()
          .ifPresentOrElse(
              testAuditRecord ->
                  assertAll(
                      () -> assertNotNull(testAuditRecord.clientId()),
                      () -> assertNotNull(testAuditRecord.clientName()),
                      () -> assertNotNull(testAuditRecord.clientIp())),
              () ->
                  fail(
                      "Expected successful patient match combination not found in dynamoDB audit table"));

      log.ifPresentOrElse(
          event -> {
            var mdc = event.getMDCPropertyMap();
            var keyValuePairsMap =
                event.getKeyValuePairs().stream()
                    .collect(
                        Collectors.toMap(pair -> pair.key, pair -> String.valueOf(pair.value)));
            var successfulCombination =
                Integer.parseInt(keyValuePairsMap.get("audit.finalDetermination"));
            assertAll(
                () -> assertEquals("127.0.0.1", mdc.get(logKey(MDC_PREFIX, CLIENT_IP_KEY))),
                () -> assertEquals("test-client", mdc.get(logKey(MDC_PREFIX, CLIENT_NAME_KEY))),
                () -> assertEquals("patientMatchAudit", keyValuePairsMap.get("logType")),
                () -> assertEquals(expectedMatchNumber.get(), successfulCombination));
          },
          () -> fail("Expected log stream audit record not found for " + testName));
    } else {
      assertTrue(
          auditRecords.isEmpty(),
          "Expected no audit records in dynamoDB audit table for " + testName);
      assertTrue(log.isEmpty(), "Expected no log stream audit records for " + testName);
    }
  }

  @Test
  void requestWithMissingHeadersFails() {
    var ctx = FhirContext.forR4();
    var params = ParametersUtil.newInstance(ctx);
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    ParametersUtil.addParameterToParameters(ctx, params, "IDIPatient", patient);

    var res =
        getFhirClient(ctx)
            .operation()
            .onType(Patient.class)
            .named("idi-match")
            .withParameters(params)
            .returnResourceType(Bundle.class);

    assertThrows(InvalidRequestException.class, res::execute);
  }

  private IQuery<Bundle> searchAuditBundle() {
    return getFhirClient().search().forResource(AuditEvent.class).returnBundle(Bundle.class);
  }

  @Test
  void testAuditEventByBene() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    var testClientId = UUID.randomUUID().toString();
    searchBundleWithUniqueClientIds(patient, testClientId);
    searchBundleWithUniqueClientIds(patient, testClientId);

    var bundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_ENTITY)
                    .exactly()
                    .identifier("Patient/-300428640"))
            .usingStyle(SearchStyleEnum.GET)
            .execute();
    bundle
        .getEntry()
        .forEach(
            e ->
                assertEquals(
                    "Patient/-300428640",
                    ((AuditEvent) e.getResource())
                        .getEntity()
                        .getFirst()
                        .getWhat()
                        .getReference()));
    bundle
        .getEntry()
        .forEach(
            e ->
                assertEquals(
                    "24",
                    ((AuditEvent) e.getResource()).getEntity().getLast().getRole().getCode()));
  }

  @Test
  void testAuditEventByBeneLimitOffset() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    var testClientId = UUID.randomUUID().toString();
    searchBundleWithUniqueClientIds(patient, testClientId);
    searchBundleWithUniqueClientIds(patient, testClientId);

    var auditRecords = getAuditRecordFromDynamo(-300428640L, testClientId);

    var bundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_ENTITY)
                    .exactly()
                    .identifier("Patient/-300428640"))
            .count(1)
            .usingStyle(SearchStyleEnum.GET)
            .execute();
    assertEquals(1, bundle.getEntry().size());
    assertEquals(
        AuditEventId.fromDynamoTimestamp(
                auditRecords.getFirst().matchedBeneSk(), auditRecords.getFirst().timestamp())
            .getIdAsString(),
        bundle.getEntry().getFirst().getResource().getIdElement().getIdPart());

    var next = bundle.getLink().stream().filter(l -> l.getRelation().equals("next")).findFirst();

    assertTrue(next.isPresent());

    var lastIndexId = next.get().getUrl().split("lastIndex=")[1];

    assertEquals(1, bundle.getEntry().size());

    var nextBundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_ENTITY)
                    .exactly()
                    .identifier("Patient/-300428640"))
            .and(new TokenClientParam("lastIndex").exactly().code(lastIndexId))
            .count(1)
            .usingStyle(SearchStyleEnum.GET)
            .execute();

    assertEquals(1, nextBundle.getEntry().size());
    assertEquals(
        AuditEventId.fromDynamoTimestamp(
                auditRecords.get(1).matchedBeneSk(), auditRecords.get(1).timestamp())
            .getIdAsString(),
        nextBundle.getEntry().getFirst().getResource().getIdElement().getIdPart());
  }

  @Test
  void testAuditEventByIds() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    var testClientId = UUID.randomUUID().toString();
    searchBundleWithUniqueClientIds(patient, testClientId);
    searchBundleWithUniqueClientIds(patient, testClientId);

    var auditRecords = getAuditRecordFromDynamo(-300428640L, testClientId);

    var auditIds =
        auditRecords.stream()
            .map(
                r ->
                    AuditEventId.fromDynamoTimestamp(r.matchedBeneSk(), r.timestamp())
                        .getIdAsString())
            .toList();
    var bundle =
        searchAuditBundle()
            .where(new TokenClientParam(AuditEvent.SP_RES_ID).exactly().codes(auditIds))
            .usingStyle(SearchStyleEnum.GET)
            .execute();
    assertEquals(auditIds.size(), bundle.getEntry().size());
    bundle
        .getEntry()
        .forEach(e -> assertTrue(auditIds.contains(e.getResource().getIdElement().getIdPart())));
  }

  @Test
  void testAuditEventById() {
    var testBene = TestBene.fromBene(getBeneficiaryFromBeneSk("-300428640"));
    var patient =
        buildRequest(
            Optional.of(testBene.firstName),
            Optional.of(testBene.lastName),
            Optional.of(testBene.birthDate),
            List.of(testBene.address),
            Optional.of(testBene.mbi),
            Optional.of(testBene.ssnLastFour));
    var testClientId = UUID.randomUUID().toString();
    searchBundleWithUniqueClientIds(patient, testClientId);

    var auditRecords = getAuditRecordFromDynamo(-300428640L, testClientId);

    List<String> auditIds =
        auditRecords.stream()
            .map(
                r ->
                    AuditEventId.fromDynamoTimestamp(r.matchedBeneSk(), r.timestamp())
                        .getIdAsString())
            .toList();
    var audit =
        getFhirClient().read().resource(AuditEvent.class).withId(auditIds.getFirst()).execute();
    assertEquals(auditIds.getFirst(), audit.getIdPart());
    // Tests that the mapping from a cert to a partner app name works
    assertEquals("Blue Button API", auditRecords.getFirst().partnerName());
  }

  @Test
  void testAuditEventByIdInvalid() {
    var res = getFhirClient().read().resource(AuditEvent.class).withId("bad_id");
    assertThrows(ResourceNotFoundException.class, res::execute);
  }

  @ParameterizedTest
  @ValueSource(strings = {"999999999999-20260101000000000", "-731271436-20260914164040787646024"})
  void testAuditEventByIdNotFound(String badId) {
    var res = getFhirClient().read().resource(AuditEvent.class).withId(badId);
    assertThrows(ResourceNotFoundException.class, res::execute);
  }

  @ParameterizedTest
  @EnumSource(SearchStyleEnum.class)
  void testAuditSnapGetById(SearchStyleEnum searchStyle) {
    var auditRecord = getAuditEventBase(-300428641L, "2026-06-11T20:40:33.828277Z");
    getAuditEventRepository().putAuditEvent(auditRecord);
    var bundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_RES_ID)
                    .exactly()
                    .codes(
                        AuditEventId.fromDynamoTimestamp(
                                auditRecord.getMatchedBeneSk(), auditRecord.getTimestamp())
                            .getIdAsString()))
            .usingStyle(searchStyle)
            .execute();
    expectFhir().scenario(searchStyle.name()).toMatchSnapshot(bundle);
  }

  @ParameterizedTest
  @EnumSource(SearchStyleEnum.class)
  void testAuditSnapByBene(SearchStyleEnum searchStyle) {
    getAuditEventRepository()
        .putAuditEvent(getAuditEventBase(-300428642L, "2026-06-12T20:40:33.828277Z"));
    getAuditEventRepository()
        .putAuditEvent(getAuditEventBase(-300428642L, "2026-06-12T20:42:33.828277Z"));
    var bundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_ENTITY)
                    .exactly()
                    .identifier("Patient/-300428642"))
            .count(1)
            .usingStyle(searchStyle)
            .execute();
    expectFhir().scenario(searchStyle.name()).toMatchSnapshot(bundle);
  }

  @Test
  void testAuditSnapByBeneLastIndex() {
    getAuditEventRepository()
        .putAuditEvent(getAuditEventBase(-300428643L, "2026-06-12T20:43:33.828277Z"));
    getAuditEventRepository()
        .putAuditEvent(getAuditEventBase(-300428643L, "2026-06-12T20:44:33.828277Z"));
    var bundle =
        searchAuditBundle()
            .where(
                new TokenClientParam(AuditEvent.SP_ENTITY)
                    .exactly()
                    .identifier("Patient/-300428643"))
            .count(1)
            .usingStyle(SearchStyleEnum.GET)
            .execute();
    var nextBundle = getFhirClient().loadPage().next(bundle).execute();
    expectFhir().scenario(SearchStyleEnum.GET.name()).toMatchSnapshot(nextBundle);
  }

  private static @NotNull AuditEventBase getAuditEventBase(Long bene, String timestamp) {
    var auditRecord = new AuditEventBase();
    auditRecord.setMatchedBeneSk(bene);
    auditRecord.setTimestamp(timestamp);
    auditRecord.setBeneSksFound(Set.of(-300428641L));
    auditRecord.setClientId("test-client-id");
    auditRecord.setClientName("test-client-name");
    auditRecord.setClientIp("127.0.0.1");
    auditRecord.setCombinationsEvaluated(
        "[{\"combination\":\"08\",\"matchType\":\"exact\",\"matchedRecords\":[{\"beneSk\": "
            + bene
            + ",\"effectiveTimestamp\":\"2020-04-26T03:44:34.223326Z\"}]}]");
    auditRecord.setFinalDetermination("08");
    return auditRecord;
  }

  @BeforeAll
  void beforeAll() {
    setupDynamoDbTable();
    setupLogAppender();
  }

  private void setupDynamoDbTable() {
    dynamoDbClient.createTable(
        CreateTableRequest.builder()
            .tableName(configuration.getPatientMatchAuditTableName())
            .keySchema(
                KeySchemaElement.builder()
                    .attributeName("matchedBeneSk")
                    .keyType(KeyType.HASH)
                    .build(),
                KeySchemaElement.builder()
                    .attributeName("timestamp")
                    .keyType(KeyType.RANGE)
                    .build())
            .attributeDefinitions(
                AttributeDefinition.builder()
                    .attributeName("matchedBeneSk")
                    .attributeType(ScalarAttributeType.N)
                    .build(),
                AttributeDefinition.builder()
                    .attributeName("timestamp")
                    .attributeType(ScalarAttributeType.S)
                    .build())
            .billingMode(BillingMode.PAY_PER_REQUEST)
            .build());
  }

  private void setupLogAppender() {
    var logger = (Logger) LoggerFactory.getLogger(LogStreamAuditLogger.class);
    logAppender = new ListAppender<>();
    logAppender.start();
    logger.addAppender(logAppender);
  }
}
