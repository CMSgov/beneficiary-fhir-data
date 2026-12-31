package gov.cms.bfd.server.ng;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ca.uhn.fhir.rest.client.interceptor.AdditionalRequestHeadersInterceptor;
import ca.uhn.fhir.rest.server.exceptions.AuthenticationException;
import gov.cms.bfd.server.ng.claim.EobProfile;
import gov.cms.bfd.server.ng.util.CertificateUtil;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import java.net.URI;
import org.hl7.fhir.r4.model.CanonicalType;
import org.hl7.fhir.r4.model.CapabilityStatement;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class ServerConfigurationIT extends IntegrationTestBase {

  static final String RESOURCE_NOT_ALLOWED_MESSAGE_FRAGMENT = "Resource not allowed.";
  static final String PUBLISHER = "Centers for Medicare & Medicaid Services";

  @DynamicPropertySource
  static void registerDynamicProperties(DynamicPropertyRegistry registry) {
    // These properties will apply to all tests in this class.
    registry.add("bfd.nonsensitive.disabled_uris_json", () -> "['/v3/fhir/ExplanationOfBenefit']");
    registry.add("bfd.nonsensitive.internal_certificate_aliases_json", () -> "['good_cert']");
  }

  @Test
  void disallowedMethodReturns405() {
    given().when().delete(getServerUrl() + "/Coverage/" + 1).then().statusCode(405);
  }

  @Test
  void nonExistentResourceReturnsDefaultError() {
    given()
        .when()
        .get(getServerBaseUrl() + "/fakeUrl")
        .then()
        .statusCode(404)
        .body(containsString("No static resource"));
  }

  @Test
  void otherEndpointsAreAllowed() {
    var fhirClient = getFhirClient();

    assertDoesNotThrow(
        () -> {
          fhirClient.read().resource(Patient.class).withId(BENE_ID_PART_A_ONLY).execute();
        },
        "Expected Patient endpoint to be accessible and not throw an exception.");

    assertDoesNotThrow(
        () -> {
          fhirClient
              .read()
              .resource(Coverage.class)
              .withId(String.format("part-b-" + BENE_ID_PART_A_ONLY))
              .execute();
        },
        "Expected Coverage endpoint to be accessible and not throw an exception.");
  }

  @Test
  void disabledEndpointAcceptsAllowedCert() {
    var fhirClient = getFhirClient();
    var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(CertificateUtil.LEAF_CERT_HEADER, "good_cert");
    fhirClient.registerInterceptor(headersInterceptor);
    assertDoesNotThrow(
        () -> fhirClient.read().resource("ExplanationOfBenefit").withId(CLAIM_ID_ADJUDICATED));
  }

  @Test
  void disabledEndpointRejectsNotAllowedCert() {
    var fhirClient = getFhirClient();
    var headersInterceptor = new AdditionalRequestHeadersInterceptor();
    headersInterceptor.addHeaderValue(CertificateUtil.LEAF_CERT_HEADER, "bad_cert");
    fhirClient.registerInterceptor(headersInterceptor);
    var readRequest =
        fhirClient.read().resource("ExplanationOfBenefit").withId(CLAIM_ID_ADJUDICATED);
    var thrown = assertThrows(AuthenticationException.class, readRequest::execute);
    assertEquals(RESOURCE_NOT_ALLOWED_MESSAGE_FRAGMENT, thrown.getResponseBody());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"/%45xplanationOfBenefit", "/ExplanationOf%42enefit", "//ExplanationOfBenefit"})
  void disabledEndpointRejectsAlternatePaths(String path) {
    given()
        .urlEncodingEnabled(false)
        .header(CertificateUtil.LEAF_CERT_HEADER, "bad_cert")
        .when()
        .get(getServerUrl() + path + "/" + CLAIM_ID_ADJUDICATED)
        .then()
        .statusCode(401)
        .body(containsString(RESOURCE_NOT_ALLOWED_MESSAGE_FRAGMENT));
  }

  @Test
  void checkCapabilityStatementTransformerWorking() {
    var fhirClient = getFhirClient();
    var metaData =
        fhirClient
            .capabilities()
            .ofType(CapabilityStatement.class)
            .accept("application/fhir+json")
            .execute();
    assertEquals("localhost", URI.create(metaData.getImplementation().getUrl()).getHost());
    assertEquals(PUBLISHER, metaData.getPublisher());
    assertEquals(
        this.configuration.getProject().getId(), metaData.getImplementation().getDescription());
    assertEquals(this.configuration.getProject().getVersion(), metaData.getSoftware().getVersion());
  }

  @Test
  void checkMalformedRequestReturns400() {
    RestAssured.given()
        .contentType(ContentType.URLENC)
        .body("%@")
        .post(getServerUrl() + "/metadata")
        .then()
        .statusCode(400);
  }

  @Test
  void capabilityStatementListsEobProfiles() {
    var fhirClient = getFhirClient();
    var metaData =
        fhirClient
            .capabilities()
            .ofType(CapabilityStatement.class)
            .accept("application/fhir+json")
            .execute();

    var eob =
        metaData.getRestFirstRep().getResource().stream()
            .filter(resource -> resource.getType().equals("ExplanationOfBenefit"))
            .findFirst()
            .orElseThrow();

    var expectedProfiles = EobProfile.getAllVersionedCanonicalUrls();
    var actualProfiles = eob.getSupportedProfile().stream().map(CanonicalType::getValue).toList();

    assertEquals(expectedProfiles, actualProfiles);
  }
}
