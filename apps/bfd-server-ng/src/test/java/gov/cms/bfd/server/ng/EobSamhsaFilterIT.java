package gov.cms.bfd.server.ng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.api.Constants;
import ca.uhn.fhir.rest.api.SearchStyleEnum;
import ca.uhn.fhir.rest.client.interceptor.AdditionalRequestHeadersInterceptor;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IReadTyped;
import ca.uhn.fhir.rest.gclient.TokenClientParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import gov.cms.bfd.server.ng.eob.EobHandler;
import gov.cms.bfd.server.ng.input.ClaimFilterOptions;
import gov.cms.bfd.server.ng.input.ClaimSearchCriteria;
import gov.cms.bfd.server.ng.input.DateTimeRange;
import gov.cms.bfd.server.ng.input.EobProfileSelection;
import gov.cms.bfd.server.ng.input.SamhsaFilterMode;
import gov.cms.bfd.server.ng.testUtil.SamhsaCertType;
import gov.cms.bfd.server.ng.util.CertificateUtil;
import gov.cms.bfd.server.ng.util.DateUtil;
import gov.cms.bfd.server.ng.util.IdrConstants;
import gov.cms.bfd.server.ng.util.SystemUrls;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Integration test that verifies SAMHSA-coded claims are filtered end-to-end.
 *
 * <p>This test loads the security labels YAML from the classpath, finds a matching claim in the
 * test database seeded by the integration test pipeline, and then asserts that requesting that
 * claim via the FHIR EOB endpoint returns no results (i.e. it was filtered).
 */
class EobSamhsaFilterIT extends IntegrationTestBase {
  private final FhirContext context = FhirContext.forR4();

  private static final Map<String, List<SecurityLabel>> SECURITY_LABELS =
      SecurityLabel.getSecurityLabels();

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_INPATIENT_NO_SAMHSA =
      9644464937470L;
  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_SNF_SWING = 1566745788569L;
  // begin System: ndc [clm_line_ndc_cd]
  private static final String NDC_MEDICATION_INSTNL_SNF_SWING = "54868503400";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_RX_PART_D = 5213363418300L;
  private static final String NDC_MEDICATION_RX_PART_D = "51285052302";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_INPATIENT = 9644464937469L;
  private static final String NDC_MEDICATION_INSTNL_INPATIENT = "54035725";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_OUTPATIENT = 1071939711299L;
  private static final String NDC_MEDICATION_INSTNL_OUTPATIENT = "93503501";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_FISS = 3159002171100L;
  private static final String NDC_MEDICATION_INSTNL_FISS = "93503601";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_CARRIER = 5312173004040L;
  private static final String NDC_MEDICATION_PROF_CARRIER = "54035613";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_DME = 6647624169500L;
  private static final String NDC_MEDICATION_PROF_DME = "51285052402";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_MCS = 3351266481501L;
  private static final String NDC_MEDICATION_PROF_MCS = "378414005";

  private static final long CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_VMS = 3351266481500L;
  private static final String NDC_MEDICATION_PROF_VMS = "378414001";
  // end System: ndc [clm_line_ndc_cd]

  private static final long CLAIM_UNIQUE_ID_FOR_ICD_10_DIAGNOSIS = 4146709784142L;
  private static final long CLAIM_UNIQUE_ID_FOR_ICD_10_PROCEDURE = 6647624169509L;
  private static final long CLAIM_UNIQUE_ID_FOR_ICD_9_DIAGNOSIS = 5312173004042L;
  private static final long CLAIM_UNIQUE_ID_FOR_ICD_9_PROCEDURE = 6103633914327L;
  private static final long CLAIM_UNIQUE_ID_FOR_DRG = 9644464937468L;
  private static final long CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522 = 9688880648059L;
  private static final long CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_523 = 3159002171180L;
  private static final long CLAIM_UNIQUE_ID_FOR_FUTURE_HCPCS = 6871761612138L;

  private static final long CLAIM_UNIQUE_ID_WITH_NO_SAMHSA = 566745788569L;
  private static final long CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES = 3233800161009L;
  private static final long CLAIM_WITH_HCPCS_IN_ICD = 6288598524935L;
  private static final long BENE_SK = 412457726;
  private static final long BENE_SK2 = 794471559;
  private static final long BENE_SK3 = 455108118;
  private static final long BENE_SK4 = 167719446;
  private static final long BENE_SK5 = 27590072;
  // BENE_SK6 == SAMHSA NDC testing
  private static final long BENE_SK6 = 528858837;

  private static final PriorAuthIdentifier NO_SAMHSA_PRIOR_AUTH_BENE_SK2 =
      new PriorAuthIdentifier(String.valueOf(BENE_SK2), "-0Y2K7HP0Y71BO");
  private static final PriorAuthIdentifier SAMHSA_PRIOR_AUTH_BENE_SK2 =
      new PriorAuthIdentifier(String.valueOf(BENE_SK2), "-Z7E63N3ROZJC9");
  private static final PriorAuthIdentifier NO_SAMHSA_HIPPS_PRIOR_AUTH_BENE_SK4 =
      new PriorAuthIdentifier(String.valueOf(BENE_SK4), "-5HYJ8PUF9JCGR");
  private static final PriorAuthIdentifier SAMHSA_PRIOR_AUTH_BENE_SK5 =
      new PriorAuthIdentifier(String.valueOf(BENE_SK5), "-NFR7SQYED0KG2");
  private static final PriorAuthIdentifier NO_SAMHSA_PRIOR_AUTH_BENE_SK5 =
      new PriorAuthIdentifier(String.valueOf(BENE_SK5), "-QB7ER58LECEVG");

  private record PriorAuthIdentifier(String beneSk, String utn) {}

  // System: icd-10-cm [clm_dgns_cd]
  private static final String ICD10_DIAGNOSIS = "F10.10";
  private static final String ICD10_DIAGNOSIS2 = "F55.2";

  // System: ICD10 [clm_prcdr_cd]
  private static final String ICD10_PROCEDURE = "HZ2ZZZZ";
  private static final String ICD10_PROCEDURE2 = "HZ57ZZZ";

  // System: icd-9-cm [clm_dgns_cd]
  private static final String ICD9_DIAGNOSIS = "291";
  private static final String ICD9_DIAGNOSIS2 = "V65.42";

  // System: ICD9 [clm_prcdr_cd]
  private static final String ICD9_PROCEDURE = "94.45";
  private static final String ICD9_PROCEDURE2 = "94.66";

  // System: HCPCS [clm_line_hcpcs_cd, hcpcs_or_cpt_or_hipps]
  private static final String HCPCS = "H0005";
  private static final String HCPCS2 = "H0050";
  private static final String FUTURE_HCPCS = "G0534";

  // System: DRG [dgns_drg_cd]
  private static final String DRG = "896";
  private static final String DRG2 = "897";
  private static final String DRG_EXPIRED1 = "522";
  private static final String DRG_EXPIRED2 = "523";

  // System: CPT [clm_line_hcpcs_cd, hcpcs_or_cpt_or_hipps]
  private static final String CPT = "99408";
  private static final String CPT2 = "0078U";

  // System: HIPPS [hcpcs_or_cpt_or_hipps]
  // Although prior authorization can have a HIPPS code, HIPPS codes are not samhsa, but we still
  // verify for it here
  private static final String HIPPS = "A0101";

  protected final List<List<String>> samhsaCodesToCheck =
      List.of(
          List.of(SystemUrls.NDC, NDC_MEDICATION_RX_PART_D),
          List.of(SystemUrls.NDC, NDC_MEDICATION_INSTNL_SNF_SWING),
          List.of(SystemUrls.NDC, NDC_MEDICATION_INSTNL_INPATIENT),
          List.of(SystemUrls.NDC, NDC_MEDICATION_INSTNL_OUTPATIENT),
          List.of(SystemUrls.NDC, NDC_MEDICATION_INSTNL_FISS),
          List.of(SystemUrls.NDC, NDC_MEDICATION_PROF_CARRIER),
          List.of(SystemUrls.NDC, NDC_MEDICATION_PROF_DME),
          List.of(SystemUrls.NDC, NDC_MEDICATION_PROF_MCS),
          List.of(SystemUrls.NDC, NDC_MEDICATION_PROF_VMS),
          List.of(SystemUrls.CMS_MS_DRG, DRG),
          List.of(SystemUrls.CMS_MS_DRG, DRG2),
          List.of(SystemUrls.CMS_MS_DRG, DRG_EXPIRED1),
          List.of(SystemUrls.CMS_MS_DRG, DRG_EXPIRED2),
          List.of(SystemUrls.CMS_HCPCS, HCPCS),
          List.of(SystemUrls.CMS_HCPCS, HCPCS2),
          List.of(SystemUrls.CMS_HCPCS, FUTURE_HCPCS),
          List.of(SystemUrls.AMA_CPT, CPT),
          List.of(SystemUrls.AMA_CPT, CPT2),
          List.of(SystemUrls.ICD_9_CM_DIAGNOSIS, ICD9_DIAGNOSIS),
          List.of(SystemUrls.ICD_9_CM_DIAGNOSIS, ICD9_DIAGNOSIS2),
          List.of(SystemUrls.ICD_10_CM_DIAGNOSIS, ICD10_DIAGNOSIS),
          List.of(SystemUrls.ICD_10_CM_DIAGNOSIS, ICD10_DIAGNOSIS2),
          List.of(SystemUrls.CMS_ICD_9_PROCEDURE, ICD9_PROCEDURE),
          List.of(SystemUrls.CMS_ICD_9_PROCEDURE, ICD9_PROCEDURE2),
          List.of(SystemUrls.CMS_ICD_10_PROCEDURE, ICD10_PROCEDURE),
          List.of(SystemUrls.CMS_ICD_10_PROCEDURE, ICD10_PROCEDURE2));

  private static final ClaimFilterOptions foundIncludeOptions =
      ClaimFilterOptions.builder()
          .samhsaFilterMode(SamhsaFilterMode.INCLUDE)
          .includeTaxNumber(false)
          .build();

  @Autowired private EobHandler eobHandler;

  private IQuery<Bundle> searchBundle(long patient, SamhsaCertType samhsaCertType) {
    return searchBundle(String.valueOf(patient), samhsaCertType);
  }

  private IQuery<Bundle> searchBundle(String patient, SamhsaCertType samhsaCertType) {
    final var fhirClient = getFhirClient();

    if (samhsaCertType != SamhsaCertType.NO_CERT) {
      final var headersInterceptor = new AdditionalRequestHeadersInterceptor();
      headersInterceptor.addHeaderValue(
          CertificateUtil.LEAF_CERT_HEADER, samhsaCertType.getCertValue());

      fhirClient.registerInterceptor(headersInterceptor);
    }

    return fhirClient
        .search()
        .forResource(ExplanationOfBenefit.class)
        .returnBundle(Bundle.class)
        .where(new TokenClientParam(ExplanationOfBenefit.SP_PATIENT).exactly().identifier(patient));
  }

  private List<ExplanationOfBenefit> getClaimsByBene(long beneSk, ClaimFilterOptions options) {
    var criteria =
        new ClaimSearchCriteria(
            beneSk,
            new DateTimeRange(),
            new DateTimeRange(),
            Optional.empty(),
            Optional.empty(),
            Collections.emptyList(),
            List.of(),
            List.of(),
            Collections.emptyList(),
            new EobProfileSelection());
    var claims = eobHandler.searchByBene(criteria, options, Optional.empty());
    return getEobFromBundle(claims);
  }

  private List<String> getClaimIdsByBene(long beneSk, ClaimFilterOptions options) {
    return getClaimsByBene(beneSk, options).stream().map(Resource::getIdPart).toList();
  }

  @Test
  void claimWithWrongCode() {
    // SAMHSA code with a mismatched system should not be removed
    var codeToCheck = "H00.34";
    assertTrue(isSensitiveCode(SystemUrls.CMS_HCPCS, normalize(codeToCheck)));
    var fetched = eobRead().withId(CLAIM_WITH_HCPCS_IN_ICD).execute();
    var diagnosis =
        fetched.getDiagnosis().stream()
            .flatMap(d -> d.getDiagnosisCodeableConcept().getCoding().stream())
            .filter(d -> d.getCode().equals(codeToCheck))
            .findFirst();
    assertTrue(diagnosis.isPresent());
    assertEquals(codeToCheck, diagnosis.get().getCode());
    assertEquals(SystemUrls.ICD_10_CM_DIAGNOSIS, diagnosis.get().getSystem());
  }

  private static Stream<Arguments> shouldFilterSamhsa() {
    return Stream.of(
        Arguments.of(
            BENE_SK,
            List.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES),
            List.of(
                CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                CLAIM_UNIQUE_ID_WITH_NO_SAMHSA,
                CLAIM_WITH_HCPCS_IN_ICD),
            List.of(CLAIM_WITH_HCPCS_IN_ICD),
            List.of(),
            List.of()),
        Arguments.of(
            BENE_SK2,
            List.of(CLAIM_UNIQUE_ID_FOR_ICD_10_DIAGNOSIS),
            List.of(),
            List.of(),
            List.of(SAMHSA_PRIOR_AUTH_BENE_SK2),
            List.of(NO_SAMHSA_PRIOR_AUTH_BENE_SK2)),
        Arguments.of(
            BENE_SK3,
            List.of(CLAIM_UNIQUE_ID_FOR_ICD_10_PROCEDURE),
            List.of(),
            List.of(),
            List.of(),
            List.of()),
        Arguments.of(
            BENE_SK4,
            List.of(CLAIM_UNIQUE_ID_FOR_ICD_9_DIAGNOSIS),
            List.of(),
            List.of(),
            List.of(),
            List.of(NO_SAMHSA_HIPPS_PRIOR_AUTH_BENE_SK4)),
        Arguments.of(
            BENE_SK5,
            List.of(CLAIM_UNIQUE_ID_FOR_ICD_9_PROCEDURE, CLAIM_UNIQUE_ID_FOR_DRG),
            List.of(),
            List.of(),
            List.of(SAMHSA_PRIOR_AUTH_BENE_SK5),
            List.of(NO_SAMHSA_PRIOR_AUTH_BENE_SK5)),
        Arguments.of(
            BENE_SK6,
            List.of(
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_RX_PART_D,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_SNF_SWING,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_INPATIENT,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_OUTPATIENT,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_FISS,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_CARRIER,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_DME,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_MCS,
                CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_VMS),
            List.of(CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_INPATIENT_NO_SAMHSA),
            List.of(),
            List.of(),
            List.of()));
  }

  private boolean isPriorAuthorization(ExplanationOfBenefit eob) {
    return eob.hasUse() && eob.getUse() == ExplanationOfBenefit.Use.PREAUTHORIZATION;
  }

  private boolean isSkippedFromBundleCheck(
      ExplanationOfBenefit eob, List<Long> skipBundleVerification) {
    // Prior-authorization EOBs don't have Long claim unique ids. Its ID is a UUID that represents
    // the resource ID and we do not want to skip verification for them.
    if (isPriorAuthorization(eob)) {
      return false;
    }
    return skipBundleVerification.contains(Long.parseLong(eob.getIdPart()));
  }

  private boolean matchesPriorAuth(ExplanationOfBenefit eob, PriorAuthIdentifier identifier) {
    var hasMatchingUtn =
        eob.getIdentifier().stream().anyMatch(id -> identifier.utn().equals(id.getValue()));
    var hasMatchingBeneSk = eob.getPatient().getReference().contains(identifier.beneSk());
    return hasMatchingUtn && hasMatchingBeneSk;
  }

  private void shouldFilterSamhsa(
      SamhsaCertType samhsaCertType,
      long beneSk,
      List<Long> samhsaClaimIds,
      List<Long> nonSamhsaClaimIds,
      List<Long> skipBundleVerification,
      List<PriorAuthIdentifier> samhsaPriorAuth,
      List<PriorAuthIdentifier> nonSamhsaPriorAuth) {
    var bundle = searchBundle(beneSk, samhsaCertType).execute();
    // Before checking for SAMHSA codes, filter any cases that won't pass
    // verification due to system/code mismatches
    var bundleClaimsToCheck =
        getEobFromBundle(bundle).stream()
            .filter(c -> !isSkippedFromBundleCheck(c, skipBundleVerification))
            .toList();
    // Bundle from endpoint should not contain any sensitive codes
    assertFalse(anyClaimsContainSamhsaCode(bundleClaimsToCheck, true));

    var allEobs = getClaimsByBene(beneSk, foundIncludeOptions);
    var priorAuthEobs = allEobs.stream().filter(this::isPriorAuthorization).toList();
    if (!samhsaPriorAuth.isEmpty()) {
      var containsAllSamhsaPriorAuths =
          samhsaPriorAuth.stream()
              .allMatch(
                  expected ->
                      priorAuthEobs.stream().anyMatch(eob -> matchesPriorAuth(eob, expected)));
      assertTrue(containsAllSamhsaPriorAuths);
    }

    if (!nonSamhsaPriorAuth.isEmpty()) {
      var containsAnyNonSamhsaPriorAuths =
          nonSamhsaPriorAuth.stream()
              .anyMatch(
                  unexpected ->
                      priorAuthEobs.stream().anyMatch(eob -> matchesPriorAuth(eob, unexpected)));

      assertTrue(containsAnyNonSamhsaPriorAuths);
    }

    // Ensure listed claims are valid
    var actualClaimIds = getClaimIdsByBene(beneSk, foundIncludeOptions);
    var allExpectedIds =
        Stream.of(
                samhsaClaimIds.stream().map(String::valueOf),
                nonSamhsaClaimIds.stream().map(String::valueOf),
                priorAuthEobs.stream().map(Resource::getIdPart))
            .flatMap(s -> s)
            .toList();
    for (var eobId : allExpectedIds) {
      assertTrue(actualClaimIds.contains(eobId));
    }

    var samhsaPriorAuthIds =
        priorAuthEobs.stream()
            .filter(
                eob ->
                    samhsaPriorAuth.stream().anyMatch(expected -> matchesPriorAuth(eob, expected)))
            .map(ExplanationOfBenefit::getIdPart)
            .toList();

    var samhsaIdStrings =
        Stream.concat(samhsaClaimIds.stream().map(String::valueOf), samhsaPriorAuthIds.stream())
            .toList();
    var allSamhsaEobs =
        allEobs.stream().filter(c -> samhsaIdStrings.contains(c.getIdPart())).toList();
    assertFalse(allSamhsaEobs.isEmpty());
    // All eobs marked as SAMHSA should contain at least one valid code.
    assertTrue(allClaimsContainSamhsaCode(allSamhsaEobs, false));

    var foundExcludeOptions =
        ClaimFilterOptions.builder()
            .samhsaFilterMode(SamhsaFilterMode.EXCLUDE)
            .includeTaxNumber(false)
            .build();

    var foundClaimIdsNoSamhsa = getClaimIdsByBene(beneSk, foundExcludeOptions);
    // Ensure SAMHSA prior authorizations EOBs are excluded.
    for (var id : samhsaPriorAuthIds) {
      assertFalse(foundClaimIdsNoSamhsa.contains(id));
    }
    // Ensure SAMHSA claims are excluded.
    for (var claimId : samhsaClaimIds) {
      assertFalse(foundClaimIdsNoSamhsa.contains(String.valueOf(claimId)));
      var read =
          eobRead()
              .withId(claimId); // prior authorizations are not supported by our read endpoint yet
      assertThrows(ResourceNotFoundException.class, read::execute);
    }

    // Ensure only non-SAMHSA prior authorizations EOBs are included.
    var nonSamhsaPriorAuthIds =
        priorAuthEobs.stream()
            .filter(
                eob ->
                    nonSamhsaPriorAuth.stream()
                        .anyMatch(expected -> matchesPriorAuth(eob, expected)))
            .map(ExplanationOfBenefit::getIdPart)
            .toList();
    for (var id : nonSamhsaPriorAuthIds) {
      assertTrue(foundClaimIdsNoSamhsa.contains(id));
    }

    // Ensure non-SAMHSA claims are included.
    for (var claimId : nonSamhsaClaimIds) {
      assertTrue(foundClaimIdsNoSamhsa.contains(String.valueOf(claimId)));
      var read =
          eobRead()
              .withId(claimId)
              .execute(); // prior authorizations are not supported by our read endpoint yet
      assertEquals(claimId.toString(), read.getIdPart());
    }

    expectFhir().scenario(String.valueOf(beneSk)).toMatchSnapshot(bundle);
  }

  @MethodSource({"shouldFilterSamhsa"})
  @ParameterizedTest
  void shouldFilterSamhsaNoCert(
      long beneSk,
      List<Long> samhsaClaimIds,
      List<Long> nonSamhsaClaimIds,
      List<Long> skipBundleVerification,
      List<PriorAuthIdentifier> samhsaPriorAuth,
      List<PriorAuthIdentifier> nonSamhsaPriorAuth) {
    shouldFilterSamhsa(
        SamhsaCertType.NO_CERT,
        beneSk,
        samhsaClaimIds,
        nonSamhsaClaimIds,
        skipBundleVerification,
        samhsaPriorAuth,
        nonSamhsaPriorAuth);
  }

  @MethodSource({"shouldFilterSamhsa"})
  @ParameterizedTest
  void shouldFilterSamhsaSamhsaNotAllowedCert(
      long beneSk,
      List<Long> samhsaClaimIds,
      List<Long> nonSamhsaClaimIds,
      List<Long> skipBundleVerification,
      List<PriorAuthIdentifier> samhsaPriorAuth,
      List<PriorAuthIdentifier> nonSamhsaPriorAuth) {
    shouldFilterSamhsa(
        SamhsaCertType.SAMHSA_NOT_ALLOWED_CERT,
        beneSk,
        samhsaClaimIds,
        nonSamhsaClaimIds,
        skipBundleVerification,
        samhsaPriorAuth,
        nonSamhsaPriorAuth);
  }

  @ValueSource(longs = {BENE_SK, BENE_SK2, BENE_SK3, BENE_SK4, BENE_SK5, BENE_SK6})
  @ParameterizedTest
  void shouldNotFilterSamhsaIfAllowedCert(long beneSk) {
    var bundle = searchBundle(beneSk, SamhsaCertType.SAMHSA_ALLOWED_CERT).execute();
    // Bundle from endpoint _should_ contain sensitive codes because the "cert" provided is allowed
    // to get SAMHSA data
    assertTrue(anyClaimsContainSamhsaCode(getEobFromBundle(bundle), true));
  }

  @Test
  void samhsaClaimsIncludeSecurityTagsWhenAllowed() {
    var beneSk = BENE_SK;
    var bundle = searchBundle(beneSk, SamhsaCertType.SAMHSA_ALLOWED_CERT).execute();

    var samhsaEob =
        getEobFromBundle(bundle).stream()
            .filter(
                eob ->
                    eob.getIdPart()
                        .equals(String.valueOf(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES)))
            .findFirst();

    assertTrue(samhsaEob.isPresent(), "Expected SAMHSA EOB found in bundle.");
    assertEquals(OUTCOME_PARTIAL, samhsaEob.get().getOutcome().toCode());

    Predicate<Coding> isSamhsaSecurityTag =
        tag ->
            SystemUrls.SAMHSA_ACT_CODE_SYSTEM_URL.equals(tag.getSystem())
                && IdrConstants.SAMHSA_SECURITY_CODE.equals(tag.getCode());

    samhsaEob.get().getMeta().getSecurity().stream()
        .filter(isSamhsaSecurityTag)
        .findFirst()
        .ifPresentOrElse(
            tag -> assertEquals(IdrConstants.SAMHSA_SECURITY_DISPLAY, tag.getDisplay()),
            () ->
                Assertions.fail(
                    "Expected SAMHSA security tag not found in EOB meta or had incorrect code/system."));

    // Snapshot only the SAMHSA EOB to avoid storing irrelevant objects.
    var snapshotBundle = new Bundle();
    snapshotBundle.setType(bundle.getType());
    snapshotBundle.addEntry().setResource(samhsaEob.get());
    expectFhir().scenario(String.valueOf(beneSk)).toMatchSnapshot(snapshotBundle);
  }

  // The following group of tests is used to ensure the validity of the test data.
  // Since the tests above are largely checking for the absence of some codes,
  // the only way to ensure the data is set up correctly is to make sure the relevant codes
  // do appear in the responses when filtering is not enabled.
  private static Stream<Arguments> ensureDiagnosis() {
    return Stream.of(
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_ICD_10_DIAGNOSIS, ICD10_DIAGNOSIS, SystemUrls.ICD_10_CM_DIAGNOSIS),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_ICD_9_DIAGNOSIS, ICD9_DIAGNOSIS, SystemUrls.ICD_9_CM_DIAGNOSIS),
        Arguments.of(
            CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES,
            ICD10_DIAGNOSIS2,
            SystemUrls.ICD_10_CM_DIAGNOSIS),
        Arguments.of(
            CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES,
            ICD9_DIAGNOSIS2,
            SystemUrls.ICD_9_CM_DIAGNOSIS));
  }

  @MethodSource
  @ParameterizedTest
  void ensureDiagnosis(long claimId, String code, String system) {

    var eob = eobHandler.find(claimId, foundIncludeOptions).get();
    var icdDiagnosis =
        eob.getDiagnosis().stream()
            .flatMap(d -> d.getDiagnosisCodeableConcept().getCoding().stream())
            .filter(
                d -> normalize(d.getCode()).equals(normalize(code)) && d.getSystem().equals(system))
            .findFirst();
    assertTrue(icdDiagnosis.isPresent());
  }

  private static Stream<Arguments> ensureProcedure() {
    return Stream.of(
        Arguments.of(
            CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES,
            ICD10_PROCEDURE2,
            SystemUrls.CMS_ICD_10_PROCEDURE),
        Arguments.of(
            CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES,
            ICD9_PROCEDURE2,
            SystemUrls.CMS_ICD_9_PROCEDURE));
  }

  @MethodSource
  @ParameterizedTest
  void ensureProcedure(long claimId, String code, String system) {

    var eob = eobHandler.find(claimId, foundIncludeOptions).get();
    var icdProcedure =
        eob.getProcedure().stream()
            .flatMap(p -> p.getProcedureCodeableConcept().getCoding().stream())
            .filter(
                p -> normalize(p.getCode()).equals(normalize(code)) && p.getSystem().equals(system))
            .findFirst();
    assertTrue(icdProcedure.isPresent());
  }

  private static Stream<Arguments> ensureHcpcs() {
    return Stream.of(
        Arguments.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES, HCPCS2, SystemUrls.CMS_HCPCS),
        Arguments.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES, CPT2, SystemUrls.AMA_CPT),
        Arguments.of(CLAIM_UNIQUE_ID_FOR_FUTURE_HCPCS, FUTURE_HCPCS, SystemUrls.CMS_HCPCS));
  }

  @MethodSource
  @ParameterizedTest
  void ensureHcpcs(long claimId, String code, String system) {

    var eob = eobHandler.find(claimId, foundIncludeOptions).get();
    var hcpcs =
        eob.getItem().stream()
            .flatMap(i -> i.getProductOrService().getCoding().stream())
            .filter(c -> c.getCode().equals(code) && c.getSystem().equals(system))
            .findFirst();
    assertTrue(hcpcs.isPresent());
  }

  private static Stream<Arguments> ensureDrg() {
    return Stream.of(
        Arguments.of(CLAIM_UNIQUE_ID_FOR_DRG, DRG, SystemUrls.CMS_MS_DRG),
        Arguments.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES, DRG2, SystemUrls.CMS_MS_DRG),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522, DRG_EXPIRED1, SystemUrls.CMS_MS_DRG),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_523, DRG_EXPIRED2, SystemUrls.CMS_MS_DRG));
  }

  @MethodSource
  @ParameterizedTest
  void ensureDrg(long claimId, String code, String system) {
    var eob = eobHandler.find(claimId, foundIncludeOptions).get();
    var drg =
        eob.getSupportingInfo().stream()
            .flatMap(i -> i.getCode().getCoding().stream())
            .filter(c -> c.getCode().equals(code) && c.getSystem().equals(system))
            .findFirst();
    assertTrue(drg.isPresent());
  }

  private static Stream<Arguments> ensureHcpcsCptHipps() {
    return Stream.of(
        Arguments.of(BENE_SK2, SAMHSA_PRIOR_AUTH_BENE_SK2, HCPCS, SystemUrls.CMS_HCPCS),
        Arguments.of(BENE_SK5, SAMHSA_PRIOR_AUTH_BENE_SK5, CPT, SystemUrls.AMA_CPT),
        Arguments.of(BENE_SK4, NO_SAMHSA_HIPPS_PRIOR_AUTH_BENE_SK4, HIPPS, SystemUrls.CMS_HIPPS));
  }

  @MethodSource
  @ParameterizedTest
  void ensureHcpcsCptHipps(
      long beneSk, PriorAuthIdentifier priorAuthIdentifier, String code, String system) {
    var allEobs = getClaimsByBene(beneSk, foundIncludeOptions);
    var priorAuth =
        allEobs.stream()
            .filter(this::isPriorAuthorization)
            .filter(eob -> matchesPriorAuth(eob, priorAuthIdentifier))
            .findFirst();
    assertTrue(priorAuth.isPresent());
    var hcpcsCptHipps =
        priorAuth.get().getItem().stream()
            .flatMap(i -> i.getProductOrService().getCoding().stream())
            .filter(c -> c.getCode().equals(code) && c.getSystem().equals(system))
            .findFirst();
    assertTrue(hcpcsCptHipps.isPresent());
  }

  private static Stream<Arguments> ensureNdc() {
    return Stream.of(
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_SNF_SWING,
            NDC_MEDICATION_INSTNL_SNF_SWING,
            SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_RX_PART_D, NDC_MEDICATION_RX_PART_D, SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_OUTPATIENT,
            NDC_MEDICATION_INSTNL_OUTPATIENT,
            SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_INPATIENT,
            NDC_MEDICATION_INSTNL_INPATIENT,
            SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_INSTNL_FISS,
            NDC_MEDICATION_INSTNL_FISS,
            SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_CARRIER,
            NDC_MEDICATION_PROF_CARRIER,
            SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_DME, NDC_MEDICATION_PROF_DME, SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_MCS, NDC_MEDICATION_PROF_MCS, SystemUrls.NDC),
        Arguments.of(
            CLAIM_UNIQUE_ID_FOR_NDC_MEDICATION_PROF_VMS, NDC_MEDICATION_PROF_VMS, SystemUrls.NDC));
  }

  @MethodSource
  @ParameterizedTest
  void ensureNdc(long claimId, String code, String system) {
    var eob = eobHandler.find(claimId, foundIncludeOptions);
    assertTrue(eob.isPresent());
    var ndc =
        eob.get().getItem().stream()
            .flatMap(i -> i.getDetail().stream())
            .flatMap(d -> d.getProductOrService().getCoding().stream())
            .filter(c -> c.getCode().equals(code) && c.getSystem().equals(system))
            .findFirst();
    assertTrue(ndc.isPresent());
  }

  /**
   * Verifies that the security_labels.yml file loads, serializes, and contains expected SAMHSA
   * codes. Ensures the file has the correct number of items and key codes are present.
   */
  @Test
  void securityLabelsYamlSerializationTest() {
    var totalItems = SECURITY_LABELS.values().stream().mapToInt(List::size).sum();
    // Serialize back to YAML
    var yaml = new org.yaml.snakeyaml.Yaml();
    var serialized = yaml.dump(SECURITY_LABELS.values().stream().flatMap(List::stream).toList());

    // Check that serialization is not empty
    assertFalse(serialized.isEmpty(), "Serialized YAML should not be empty");

    // security_labels.yml has 927 active and 2 inactive items
    assertEquals(929, totalItems, "Expected 929 items, got: " + totalItems);

    for (var code : samhsaCodesToCheck) {
      assertTrue(checkSamhsaCode(SecurityLabel.normalize(code.get(1))));
    }

    // Ensure the security labels file doesn't contain any unexpected systems
    var allowedSystems =
        Set.of(
            SystemUrls.NDC,
            SystemUrls.ICD_9_CM_DIAGNOSIS,
            SystemUrls.CMS_ICD_9_PROCEDURE,
            SystemUrls.ICD_10_CM_DIAGNOSIS,
            SystemUrls.CMS_ICD_10_PROCEDURE,
            SystemUrls.AMA_CPT,
            SystemUrls.CMS_HCPCS,
            SystemUrls.CMS_MS_DRG);
    var samhsaSystems = SECURITY_LABELS.keySet();

    assertEquals(allowedSystems, samhsaSystems);
  }

  private IReadTyped<ExplanationOfBenefit> eobRead() {
    return getFhirClient().read().resource(ExplanationOfBenefit.class);
  }

  private boolean isSensitiveCode(String system, String code) {
    return SECURITY_LABELS.get(system).stream().anyMatch(s -> s.getCode().equals(code));
  }

  private boolean allClaimsContainSamhsaCode(
      List<ExplanationOfBenefit> fhirClaims, boolean validateDates) {
    return fhirClaims.stream().allMatch(e -> containsAnySamhsaCode(e, validateDates));
  }

  private boolean anyClaimsContainSamhsaCode(
      List<ExplanationOfBenefit> fhirClaims, boolean validateDates) {
    return fhirClaims.stream().anyMatch(e -> containsAnySamhsaCode(e, validateDates));
  }

  private boolean containsAnySamhsaCode(ExplanationOfBenefit eob, boolean validateDates) {
    var json = normalize(context.newJsonParser().encodeResourceToString(eob));

    for (var entry : SECURITY_LABELS.values().stream().flatMap(Collection::stream).toList()) {
      if (!matchesCode(json, entry)) {
        continue;
      }
      if (!validateDates) {
        return true;
      }
      var eobEnd = getSamhsaValidationDate(eob);
      var eobAfter = eobEnd.after(DateUtil.toDate(entry.getEndDate()));
      var eobBefore = eobEnd.before(DateUtil.toDate(entry.getStartDate()));
      if (!eobAfter && !eobBefore) {
        return true;
      }
    }
    return false;
  }

  private Date getSamhsaValidationDate(ExplanationOfBenefit eob) {
    return (isPriorAuthorization(eob))
        ? eob.getPreAuthRefPeriod().getFirst().getEnd()
        : eob.getBillablePeriod().getEnd();
  }

  private boolean matchesCode(String json, SecurityLabel entry) {
    var target = normalize(entry.getCode());
    // This can produce false positives, but it will be safer to set up the test data to avoid
    // this than to try to limit the fields we check against
    return json.contains("\"code\":" + target)
        || json.contains(String.format("\"code\":\"%s\"", target));
  }

  private boolean checkSamhsaCode(String samhsaCode) {
    return SECURITY_LABELS.values().stream()
        .flatMap(List::stream)
        .anyMatch(entry -> samhsaCode.equals(entry.getCode()));
  }

  private String normalize(String val) {
    return val.trim().replace(".", "").toLowerCase();
  }

  static Stream<Arguments> provideSecurityScenarios() {
    return Stream.of(SearchStyleEnum.values())
        .flatMap(
            style ->
                Stream.of(
                    Arguments.of(
                        "NoCert_SamhsaRequested_NoSamhsa",
                        List.of(List.of(securityClause(SecurityModifier.NONE, samhsaCodeOnly()))),
                        SamhsaCertType.NO_CERT,
                        List.of(
                            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                            CLAIM_WITH_HCPCS_IN_ICD,
                            CLAIM_UNIQUE_ID_WITH_NO_SAMHSA),
                        false,
                        style),
                    Arguments.of(
                        "NotAllowedCert_SamhsaRequested_NoSamhsa",
                        List.of(
                            List.of(securityClause(SecurityModifier.NONE, samhsaCodeAndSystem()))),
                        SamhsaCertType.SAMHSA_NOT_ALLOWED_CERT,
                        List.of(
                            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                            CLAIM_WITH_HCPCS_IN_ICD,
                            CLAIM_UNIQUE_ID_WITH_NO_SAMHSA),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_SamhsaCodeRequested_OnlySamhsa",
                        List.of(List.of(securityClause(SecurityModifier.NONE, samhsaCodeOnly()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_SamhsaCodeAndSystemRequested_OnlySamhsa",
                        List.of(
                            List.of(securityClause(SecurityModifier.NONE, samhsaCodeAndSystem()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(CLAIM_UNIQUE_ID_WITH_MULTIPLE_SAMHSA_CODES),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_InvalidCodeRequest_NoClaims",
                        List.of(
                            List.of(securityClause(SecurityModifier.NONE, invalidSamhsaCode()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(),
                        true,
                        style),
                    Arguments.of(
                        "AllowedCert_SamhsaAndNonSamhsa_NoClaims",
                        List.of(
                            List.of(securityClause(SecurityModifier.NONE, samhsaCodeOnly())),
                            List.of(securityClause(SecurityModifier.NOT, samhsaCodeAndSystem()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(),
                        true,
                        style),
                    Arguments.of(
                        "AllowedCert_SamhsaOrNonSamhsa_AllClaims",
                        List.of(
                            List.of(
                                securityClause(SecurityModifier.NOT, samhsaCodeAndSystem()),
                                securityClause(SecurityModifier.NONE, samhsaCodeAndSystem()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(
                            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                            CLAIM_WITH_HCPCS_IN_ICD,
                            CLAIM_UNIQUE_ID_WITH_NO_SAMHSA),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_ExcludedSamhsaCodeRequested_NoSamhsa",
                        List.of(List.of(securityClause(SecurityModifier.NOT, samhsaCodeOnly()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(
                            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                            CLAIM_WITH_HCPCS_IN_ICD,
                            CLAIM_UNIQUE_ID_WITH_NO_SAMHSA),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_ExcludedSamhsaCodeAndSystemRequested_NoSamhsa",
                        List.of(
                            List.of(securityClause(SecurityModifier.NOT, samhsaCodeAndSystem()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(
                            CLAIM_UNIQUE_ID_FOR_DRG_WITH_EXPIRED_CODE_522,
                            CLAIM_WITH_HCPCS_IN_ICD,
                            CLAIM_UNIQUE_ID_WITH_NO_SAMHSA),
                        false,
                        style),
                    Arguments.of(
                        "AllowedCert_ExcludedSamhsaCodeRequested_InvalidCode_NoClaims",
                        List.of(List.of(securityClause(SecurityModifier.NOT, invalidSamhsaCode()))),
                        SamhsaCertType.SAMHSA_ALLOWED_CERT,
                        List.of(),
                        true,
                        style)));
  }

  @MethodSource({"provideSecurityScenarios"})
  @ParameterizedTest
  void eobSearchBySecurity(
      String scenarioName,
      List<List<SecurityClause>> securityScenarios,
      SamhsaCertType certType,
      List<Long> expectedClaimIds,
      boolean expectException,
      SearchStyleEnum searchStyle) {
    var query = searchBundle(BENE_SK, certType);
    var paramName = new StringBuilder(Constants.PARAM_SECURITY);

    for (var securityScenario : securityScenarios) {
      if (securityScenario.getFirst().modifier() == SecurityModifier.NOT) {
        paramName.append(":not");
      }
      if (securityScenario.size() == 1) {
        var clause = securityScenario.getFirst();
        var coding = clause.coding();

        query.and(
            new TokenClientParam(paramName.toString())
                .exactly()
                .systemAndCode(coding.getSystem(), coding.getCode()));
      } else {
        var joinedOrValues = securityScenario.stream().map(SecurityClause::coding).toList();
        query.and(
            new TokenClientParam(paramName.toString())
                .exactly()
                .codings(joinedOrValues.toArray(new Coding[0])));
      }
    }

    if (expectException) {
      assertThrows(
          InvalidRequestException.class,
          query.usingStyle(searchStyle)::execute,
          "Should throw InvalidRequestException: " + scenarioName);
    } else {
      var eobBundle = query.usingStyle(searchStyle).execute();
      var actualClaimsIds =
          getEobFromBundle(eobBundle).stream()
              .map(ExplanationOfBenefit::getIdPart)
              .map(Long::parseLong)
              .toList();

      assertTrue(
          expectedClaimIds.containsAll(actualClaimsIds)
              && actualClaimsIds.containsAll(expectedClaimIds),
          "Returned claim IDs did not match expected IDs for scenario " + scenarioName);
    }
  }

  private static Coding security(String system, String code) {
    return new Coding(system, code, null);
  }

  private static Coding samhsaCodeOnly() {
    return security(null, IdrConstants.SAMHSA_SECURITY_CODE);
  }

  private static Coding samhsaCodeAndSystem() {
    return security(SystemUrls.SAMHSA_ACT_CODE_SYSTEM_URL, IdrConstants.SAMHSA_SECURITY_CODE);
  }

  private static Coding invalidSamhsaCode() {
    return security(SystemUrls.SAMHSA_ACT_CODE_SYSTEM_URL, "42CFR");
  }

  private enum SecurityModifier {
    NONE,
    NOT
  }

  private record SecurityClause(SecurityModifier modifier, Coding coding) {}

  private static SecurityClause securityClause(SecurityModifier modifier, Coding coding) {
    return new SecurityClause(modifier, coding);
  }
}
