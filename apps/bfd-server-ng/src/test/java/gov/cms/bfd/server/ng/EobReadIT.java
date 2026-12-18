package gov.cms.bfd.server.ng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.uhn.fhir.rest.gclient.IReadTyped;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import gov.cms.bfd.server.ng.claim.model.common.BlueButtonSupportingInfoCategory;
import gov.cms.bfd.server.ng.claim.model.professional.entities.ClaimProfessionalCmsNch;
import gov.cms.bfd.server.ng.eob.EobResourceProvider;
import io.restassured.RestAssured;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.assertj.core.util.DateUtil;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.annotation.Autowired;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EobReadIT extends IntegrationTestBase {

  @Autowired private EobResourceProvider eobResourceProvider;
  @Mock HttpServletRequest request;

  private IReadTyped<ExplanationOfBenefit> eobRead() {
    return getFhirClient().read().resource(ExplanationOfBenefit.class);
  }

  @Test
  void eobReadValidLong() {
    var eob = eobRead().withId(Long.parseLong(CLAIM_ID_ADJUDICATED)).execute();
    assertFalse(eob.isEmpty());
    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadValidString() {
    var eob = eobRead().withId(CLAIM_ID_ADJUDICATED).execute();
    assertFalse(eob.isEmpty());
    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadPhase1() {
    var eob = eobRead().withId(CLAIM_ID_PHASE_1).execute();
    assertFalse(eob.isEmpty());
    assertEquals("PARTIAL", eob.getOutcome().name());
    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadPhase2() {
    var eob = eobRead().withId(CLAIM_ID_PHASE_2).execute();
    assertFalse(eob.isEmpty());
    assertEquals("PARTIAL", eob.getOutcome().name());
    expectFhir().toMatchSnapshot(eob);
  }

  /*
  * * both present win over later thru
    clm_dt_sgntr: 322823692140 (missing thru)
    ocrnc_sgntr: -030450810
        -- winner has both present, ocrnc
            -- from: 1970-01-01 thru: 2021-10-04
    clm_uniq_id: 1071939711294
  * */
  @Test
  void eobReadValidateOcrncLogic1() {
    var eob = eobRead().withId(CLAIM_ID_OCRNC_1).execute();
    assertFalse(eob.isEmpty());
    validateOcrnc(
        eob,
        Map.of(
            BlueButtonSupportingInfoCategory.CLM_NCVRD_FROM_DT.name(), DateUtil.parse("1970-01-01"),
            BlueButtonSupportingInfoCategory.CLM_NCVRD_THRU_DT.name(),
                DateUtil.parse("2021-10-04")));
    expectFhir().toMatchSnapshot(eob);
  }

  /*
  * * assuming both-present: later thru wins
    clm_dt_sgntr: 322823692141
        -- 10-04 thru >  10-03 thru
        -- from: 10-03, thru 10-04
    ocrnc_sgntr: -785106626
    clm_uniq_id: 1071939711295
  * */
  @Test
  void eobReadValidateOcrncLogic2() {
    var eob = eobRead().withId(CLAIM_ID_OCRNC_2).execute();
    assertFalse(eob.isEmpty());
    validateOcrnc(
        eob,
        Map.of(
            BlueButtonSupportingInfoCategory.CLM_NCVRD_FROM_DT.name(), DateUtil.parse("2021-10-03"),
            BlueButtonSupportingInfoCategory.CLM_NCVRD_THRU_DT.name(),
                DateUtil.parse("2021-10-04")));
    expectFhir().toMatchSnapshot(eob);
  }

  /*
  * * assuming both-present, same thru: later from wins
      clm_dt_sgntr_sk: 322823692142
      ocrnc_sgntr_sk: -544235252
          -- winner because 10-03 from > 10-02 from
          -- from 10-03, thru 10-03
      clm_uniq_id: 1071939711296
  * */
  @Test
  void eobReadValidateOcrncLogic3() {
    var eob = eobRead().withId(CLAIM_ID_OCRNC_3).execute();
    assertFalse(eob.isEmpty());
    validateOcrnc(
        eob,
        Map.of(
            BlueButtonSupportingInfoCategory.CLM_NCVRD_FROM_DT.name(), DateUtil.parse("2021-10-03"),
            BlueButtonSupportingInfoCategory.CLM_NCVRD_THRU_DT.name(),
                DateUtil.parse("2021-10-03")));
    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadIdNotFound() {
    var readWithId = eobRead().withId("999");
    assertThrows(ResourceNotFoundException.class, readWithId::execute);
  }

  @Test
  void eobReadInvalidIdBadRequest() {
    var readWithId = eobRead().withId("abc");
    assertThrows(InvalidRequestException.class, readWithId::execute);
  }

  @Test
  void eobReadProfessionalClaim() {
    var eob = eobRead().withId(Long.parseLong(CLAIM_ID_PROFESSIONAL)).execute();

    assertFalse(eob.isEmpty());
    assertFalse(hasTaxNumberExtension(eob));
    assertEquals(ExplanationOfBenefit.RemittanceOutcome.PARTIAL, eob.getOutcome());

    assertTrue(
        eob.getMeta().getProfile().stream()
            .anyMatch(p -> p.getValue().contains("Professional-NonClinician")));

    assertTrue(
        hasClaimLineNdcCoding(eob),
        String.format("Expected professional claim to include NDC code '%s'", CLAIM_LINE_NDC_CODE));

    var insurance =
        eob.getInsurance().stream()
            .filter(i -> i.hasCoverage() && i.getCoverage().hasDisplay())
            .findFirst();

    if (insurance.isPresent()) {
      var display = insurance.get().getCoverage().getDisplay();
      assertEquals("Part B", display);
    }

    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadProfessionalClaimIncludesTaxNumberWhenHeaderTrue() {
    var eob =
        eobReadWithIncludeTaxNumbersHeader("true")
            .withId(Long.parseLong(CLAIM_ID_PROFESSIONAL))
            .execute();

    assertFalse(eob.isEmpty());
    assertTrue(hasTaxNumberExtension(eob));
  }

  @Test
  void eobReadProfessionalClaimDoesNotIncludeTaxNumberWhenHeaderFalse() {
    var eob =
        eobReadWithIncludeTaxNumbersHeader("false")
            .withId(Long.parseLong(CLAIM_ID_PROFESSIONAL))
            .execute();

    assertFalse(eob.isEmpty());
    assertFalse(hasTaxNumberExtension(eob));
  }

  @Test
  void eobReadProfessionalClaimBillingOrg() {
    var eob = eobRead().withId(Long.parseLong(CLAIM_ID_PROFESSIONAL_ORG)).execute();
    assertFalse(eob.isEmpty());
    assertFalse(hasTaxNumberExtension(eob));
    expectFhir().toMatchSnapshot(eob);
  }

  @Test
  void eobReadNonLatestProfessionalIsNotReturned() {
    var claims =
        entityManager
            .createQuery(
                """
                SELECT c
                FROM ClaimProfessionalCmsNch c
                JOIN FETCH c.claimItems cl
                WHERE c.claimUniqueId = :claimId
                """,
                ClaimProfessionalCmsNch.class)
            .setParameter("claimId", Long.parseLong(CLAIM_ID_PROFESSIONAL_NON_LATEST))
            .getResultList();
    // Precondition - claim should be available in the db
    assertFalse(claims.isEmpty());
    var eobRequest = eobRead().withId(Long.parseLong(CLAIM_ID_PROFESSIONAL_NON_LATEST));
    assertThrows(ResourceNotFoundException.class, eobRequest::execute);
  }

  @ParameterizedTest
  @EmptySource
  void eobReadNoIdBadRequest(String id) {
    // Using RestAssured here because HAPI FHIR doesn't let us send a request with a blank ID
    RestAssured.get(getServerUrl() + "/ExplanationOfBenefit" + id).then().statusCode(400);
  }
}
