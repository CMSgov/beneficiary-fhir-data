package gov.cms.bfd.server.ng.util;

/** URLs used for FHIR systems. */
public class SystemUrls {

  // Private constructor to prevent instantiation
  private SystemUrls() {
    // Intentionally empty
  }

  // region Profiles

  /**
   * <a href="https://hl7.org/fhir/us/carin-bb/STU2.1/StructureDefinition-C4BB-Patient.html">C4BB
   * Patient 2.2.0.</a>
   */
  public static final String PROFILE_C4BB_PATIENT_2_2_0 =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-Patient|2.2.0";

  /**
   * <a href="https://hl7.org/fhir/us/core/STU7.0/StructureDefinition-us-core-patient.html">US Core
   * Patient 7.0.0.</a>
   */
  public static final String PROFILE_US_CORE_PATIENT_7_0_0 =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-patient|7.0.0";

  /**
   * URL for the CARIN Blue Button (C4BB) Coverage Profile, version 2.2.0. <a
   * href="http://hl7.org/fhir/us/carin-bb/STU2.1/StructureDefinition-C4BB-Coverage.html">C4BB
   * Coverage 2.2.0</a>
   */
  public static final String PROFILE_C4BB_COVERAGE_2_2_0 =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-Coverage|2.2.0";

  /**
   * <a href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Patient">CARIN Digital
   * Insurance Card 1.1.0.</a>
   */
  public static final String PROFILE_C4DIC_PATIENT_1_1_0 =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Patient";

  /**
   * URL for the US Core Coverage Profile, version 7.0.0. <a
   * href="http://hl7.org/fhir/us/core/STU7.0/StructureDefinition-us-core-coverage.html">US Core
   * Coverage 7.0.0</a>
   */
  public static final String PROFILE_US_CORE_COVERAGE_7_0_0 =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-coverage|7.0.0";

  /**
   * URL for the CARIN Digital Insurance Card Coverage Profile, version 1.1.0. <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Coverage">CARIN Digital
   * Insurance Card Coverage 1.1.0</a>
   */
  public static final String PROFILE_C4DIC_COVERAGE_1_1_0 =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Coverage";

  /**
   * URL for the CARIN Blue Button (C4BB) Organization Profile, version 2.2.0. Used for the
   * contained CMS Organization. <a
   * href="http://hl7.org/fhir/us/carin-bb/STU2.1/StructureDefinition-C4BB-Organization.html">C4BB
   * Organization 2.2.0</a>
   */
  public static final String PROFILE_C4BB_ORGANIZATION_2_2_0 =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-Organization|2.2.0";

  /**
   * URL for the CARIN Digital Insurance Card (C4DIC) Organization Profile, version 1.1.0. Used for
   * the referenced CMS Organization. <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Organization">C4DIC
   * Organization 1.1.0</a>
   */
  public static final String PROFILE_C4DIC_ORGANIZATION =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Organization";

  /**
   * URL for the Prior Auth Resource Profile, version 2.1.0. Used for the referenced Prior Auth
   * Explanation of Benefit. <a
   * href="http://hl7.org/fhir/us/davinci-pdex/StructureDefinition/pdex-priorauthorization">Prior
   * Auth 2.1.0</a>
   */
  public static final String PROFILE_PRIOR_AUTH =
      "http://hl7.org/fhir/us/davinci-pdex/StructureDefinition/pdex-priorauthorization";

  /** CMS Blue Button ExplanationOfBenefit Pharmacy profile. */
  public static final String PROFILE_CMS_EOB_PHARMACY =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Pharmacy";

  /** CMS Blue Button ExplanationOfBenefit Inpatient Institutional profile. */
  public static final String PROFILE_CMS_EOB_INPATIENT_INSTITUTIONAL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Inpatient-Institutional";

  /** CMS Blue Button ExplanationOfBenefit Outpatient Institutional profile. */
  public static final String PROFILE_CMS_EOB_OUTPATIENT_INSTITUTIONAL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Outpatient-Institutional";

  /** CMS Blue Button ExplanationOfBenefit Professional NonClinician profile. */
  public static final String PROFILE_CMS_EOB_PROFESSIONAL_NONCLINICIAN =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CMS-ExplanationOfBenefit-Professional-NonClinician";

  /** C4BB ExplanationOfBenefit Pharmacy profile. */
  public static final String PROFILE_C4BB_EOB_PHARMACY =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Pharmacy";

  /** C4BB ExplanationOfBenefit Inpatient Institutional profile. */
  public static final String PROFILE_C4BB_EOB_INPATIENT_INSTITUTIONAL =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Inpatient-Institutional";

  /** C4BB ExplanationOfBenefit Outpatient Institutional profile. */
  public static final String PROFILE_C4BB_EOB_OUTPATIENT_INSTITUTIONAL =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Outpatient-Institutional";

  /** C4BB ExplanationOfBenefit Professional NonClinician profile. */
  public static final String PROFILE_C4BB_EOB_PROFESSIONAL_NONCLINICIAN =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Professional-NonClinician";

  /** C4BB ExplanationOfBenefit Pharmacy Basis profile. */
  public static final String PROFILE_C4BB_EOB_PHARMACY_BASIS =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Pharmacy-Basis";

  /** C4BB ExplanationOfBenefit Inpatient Institutional Basis profile. */
  public static final String PROFILE_C4BB_EOB_INPATIENT_INSTITUTIONAL_BASIS =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Inpatient-Institutional-Basis";

  /** C4BB ExplanationOfBenefit Outpatient Institutional Basis profile. */
  public static final String PROFILE_C4BB_EOB_OUTPATIENT_INSTITUTIONAL_BASIS =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Outpatient-Institutional-Basis";

  /** C4BB ExplanationOfBenefit Professional NonClinician Basis profile. */
  public static final String PROFILE_C4BB_EOB_PROFESSIONAL_NONCLINICIAN_BASIS =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-ExplanationOfBenefit-Professional-NonClinician-Basis";

  /** Version for C4BB EoB profiles . */
  public static final String PROFILE_C4BB_VERSION = "2.2.0";

  // endregion

  /**
   * System URL for the HL7 Subscriber Relationship code system. Used for {@code
   * Coverage.relationship.coding.system}. <a
   * href="http://terminology.hl7.org/CodeSystem/subscriber-relationship">Subscriber
   * Relationship</a>
   */
  public static final String SYS_SUBSCRIBER_RELATIONSHIP =
      "http://terminology.hl7.org/CodeSystem/subscriber-relationship";

  /**
   * System URL for the NAHDO Standard Payer Type/Product/Plan (SOPT) code system. Used for {@code
   * Coverage.type.coding.system}. <a href="https://nahdo.org/sopt">NAHDO SOPT</a>
   */
  public static final String SYS_SOPT = "https://nahdo.org/sopt";

  /**
   * System URL for the HL7 Coverage Class code system. Used for {@code
   * Coverage.class.type.coding.system}. <a
   * href="http://terminology.hl7.org/CodeSystem/coverage-class">Coverage Class</a>
   */
  public static final String SYS_COVERAGE_CLASS =
      "http://terminology.hl7.org/CodeSystem/coverage-class";

  /**
   * System URL for the HL7 Contact Entity Type code system. Used for {@code
   * Organization.contact.purpose.coding.system}. <a
   * href="http://terminology.hl7.org/CodeSystem/contactentity-type">Contact Entity Type</a>
   */
  public static final String SYS_CONTACT_ENTITY_TYPE =
      "http://terminology.hl7.org/CodeSystem/contactentity-type";

  /**
   * Extension URL for BFD Medicare Status Code. Source: V2_MDCR_BENE_MDCR_STUS.BENE_MDCR_STUS_CD <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-STUS-CD">BENE-MDCR-STUS-CD
   * Extension</a>
   */
  public static final String EXT_BENE_MDCR_STUS_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-STUS-CD";

  /**
   * Extension URL for BFD Entitlement Buy-In Indicator Code. Source: V2_MDCR_BENE_TP.BENE_BUYIN_CD
   * <a href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-BUYIN-CD">BENE-BUYIN-CD
   * Extension</a>
   */
  public static final String EXT_BENE_BUYIN_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-BUYIN-CD";

  /**
   * Extension URL for BFD Medicare Entitlement Status Code. Source:
   * BENE_MDCR_ENTLMT.BENE_MDCR_ENTLMT_STUS_CD (from v2_mdcr_bene_mdcr_entlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-ENTLMT-STUS-CD">BENE-MDCR-ENTLMT-STUS-CD
   * Extension</a>
   */
  public static final String EXT_BENE_MDCR_ENTLMT_STUS_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-ENTLMT-STUS-CD";

  /**
   * Extension URL for BFD Medicare Enrollment Reason Code. Source:
   * V2_BENE_MDCR_ENTLMT.BENE_MDCR_ENRLMT_RSN_CD (from v2_mdcr_bene_mdcr_entlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ENRLMT-RSN-CD">BENE-ENRLMT-RSN-CD
   * Extension</a>
   */
  public static final String EXT_BENE_ENRLMT_RSN_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ENRLMT-RSN-CD";

  /**
   * Extension URL for BFD Contract Number. Source: V2_MDCR_BENE_MAPD_ENRLMT.BENE_CNTRCT_NUM (from
   * v2_mdcr_bene_mapd_enrlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CNTRCT-NUM">BENE-CNTRCT-NUM
   * Extension</a>
   */
  public static final String EXT_BENE_CNTRCT_NUM_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CNTRCT-NUM";

  /**
   * Extension URL for BFD Plan Beneficiary Package Number. Source:
   * V2_MDCR_BENE_MAPD_ENRLMT.BENE_PBP_NUM (from v2_mdcr_bene_mapd_enrlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-PBP-NUM">BENE-PBP-NUM
   * Extension</a>
   */
  public static final String EXT_BENE_PBP_NUM_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-PBP-NUM";

  /**
   * Extension URL for BFD Contract Plan Beneficiary Package Segment Number. Source:
   * V2_MDCR_CNTRCT_PBP_SGMT.CNTRCT_PBP_SGMT_NUM (from v2_mdcr_cntrct_pbp_sgmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CNTRCT-PBP-SGMT-NUM">CNTRCT-PBP-SGMT-NUM
   * Extension</a>
   */
  public static final String EXT_CNTRCT_PBP_SGMT_NUM_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CNTRCT-PBP-SGMT-NUM";

  /**
   * Extension URL for BFD Beneficiary Enrollment Employer Subsidy Switch Indication. Source:
   * V2_MDCR_BENE_MAPD_ENRLMT.BENE_ENRLMT_EMPLR_SBSDY_SW (from v2_mdcr_bene_mapd_enrlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ENRLMT-EMPLR-SBSDY-SW">BENE-ENRLMT-EMPLR-SBSDY-SW
   * Extension</a>
   */
  public static final String EXT_BENE_ENRLMT_EMPLR_SBSDY_SW_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ENRLMT-EMPLR-SBSDY-SW";

  /**
   * System URL for the BFD/BlueButton Beneficiary Enrollment Employer Subsidy Switch Indication.
   * Used for the coding in the BENE-ENRLMT-EMPLR-SBSDY-SW extension. <a href=
   * "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ENRLMT-EMPLR-SBSDY-SW">BENE-ENRLMT-EMPLR-SBSDY-SW
   * CodeSystem</a>
   */
  public static final String SYS_BENE_ENRLMT_EMPLR_SBSDY_SW =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ENRLMT-EMPLR-SBSDY-SW";

  /**
   * Extension URL for BFD Medicare Coverage Type Code. Source:
   * V2_MDCR_BENE_MAPD_ENRLMT.BENE_CVRG_TYPE_CD (from v2_mdcr_bene_mapd_enrlmt) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CVRG-TYPE-CD">BENE-CVRG-TYPE-CD
   * Extension</a>
   */
  public static final String EXT_BENE_CVRG_TYPE_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CVRG-TYPE-CD";

  /**
   * Extension URL for BFD Low Income Subsidy Copayment Level Code. Source:
   * V2_MDCR_BENE_CMBND_LIS.BENE-CMBND-DEEMD-COPMT-LVL-ID (from v2_mdcr_bene_cmbnd_lis) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-COPMT-LVL-ID">BENE-CMBND-DEEMD-COPMT-LVL-ID
   * Extension</a>
   */
  public static final String EXT_BENE_CMBND_DEEMD_COPMT_LVL_ID_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-COPMT-LVL-ID";

  /**
   * System URL for the BFD/BlueButton Low Income Subsidy Copayment Level Code system. Used for the
   * coding in the BENE-CMBND-DEEMD-COPMT-LVL-ID extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-CMBND-DEEMD-COPMT-LVL-ID">BENE-CMBND-DEEMD-COPMT-LVL-ID
   * CodeSystem</a>
   */
  public static final String SYS_BENE_CMBND_DEEMD_COPMT_LVL_ID =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-CMBND-DEEMD-COPMT-LVL-ID";

  /**
   * Extension URL for Carrier line Reduced Payment Physician Assistant Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_PHYSN_ASTNT_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PHYSN-ASTNT-CD">Extension</a>
   */
  public static final String EXT_CLM_PHYSN_ASTNT_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PHYSN-ASTNT-CD";

  /**
   * System URL for the BFD/BlueButton Carrier line Reduced Payment Physician Assistant Code System.
   * Used for the coding in the CLM-PHYSN-ASTNT-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PHYSN-ASTNT-CD">CLM-PHYSN-ASTNT-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_PHYSN_ASTNT_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PHYSN-ASTNT-CD";

  /**
   * Extension URL for Claim Federal Type of Service Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_FED_TYPE_SRVC_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-FED-TYPE-SRVC-CD">Extension</a>
   */
  public static final String EXT_CLM_FED_TYPE_SRVC_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-FED-TYPE-SRVC-CD";

  /**
   * System URL for the BFD/BlueButton Carrier line Reduced Payment Physician Assistant Code System.
   * Used for the coding in the CLM-FED-TYPE-SRVC-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-FED-TYPE-SRVC-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_FED_TYPE_SRVC_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-FED-TYPE-SRVC-CD";

  /**
   * Extension URL for Claim Line Carrier Health Professional Shortage Area Scarcity Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_LINE_CARR_HPSA_SCRCTY_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-LINE-CARR-HPSA-SCRCTY-CD">Extension</a>
   */
  public static final String EXT_CLM_LINE_CARR_HPSA_SCRCTY_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-LINE-CARR-HPSA-SCRCTY-CD";

  /**
   * System URL for the BFD/BlueButton Claim Line Carrier Health Professional Shortage Area Scarcity
   * Code System. Used for the coding in the CLM-LINE-CARR-HPSA-SCRCTY-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-LINE-CARR-HPSA-SCRCTY-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_LINE_CARR_HPSA_SCRCTY_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-LINE-CARR-HPSA-SCRCTY-CD";

  /**
   * Extension URL for Claim Facility Provider Oscar Number. Source:
   * V2_MDCR_CLM_LINE.CLM_FAC_PRVDR_OSCAR_NUM (from v2_mdcr_clm_line) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-FAC-PRVDR-OSCAR-NUM">Extension</a>
   */
  public static final String EXT_CLM_FAC_PRVDR_OSCAR_NUM_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-FAC-PRVDR-OSCAR-NUM";

  /**
   * Extension URL for Payment Code. Source: V2_MDCR_CLM_LINE_PRFNL.CLM_PMT_80_100_CD (from
   * v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PMT-80-100-CD">Extension</a>
   */
  public static final String EXT_CLM_PMT_80_100_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PMT-80-100-CD";

  /**
   * System URL for the BFD/BlueButton Payment Code System. Used for the coding in the
   * CLM-PMT-80-100-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PMT-80-100-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_PMT_80_100_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PMT-80-100-CD";

  /**
   * System URL for the BFD/BlueButton Claim Place Of Service Code System. Used for the coding in
   * the CLM-POS-CD location. <a
   * href="https://www.cms.gov/Medicare/Coding/place-of-service-codes/Place_of_Service_Code_Set">CodeSystem</a>
   */
  public static final String SYS_CLM_POS_CD =
      "https://www.cms.gov/Medicare/Coding/place-of-service-codes/Place_of_Service_Code_Set";

  /**
   * Extension URL for Claim Pricing Locality Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_PRCNG_LCLTY_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRCNG-LCLTY-CD">CLM-PRCNG-LCLTY-CD
   * Extension</a>
   */
  public static final String EXT_CLM_PRCNG_LCLTY_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRCNG-LCLTY-CD";

  /**
   * System URL for the BFD/BlueButton Claim Pricing Locality Code System. Used for the coding in
   * the CLM-PRCNG-LCLTY-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRCNG-LCLTY-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_PRCNG_LCLTY_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRCNG-LCLTY-CD";

  /**
   * Extension URL for Claim Primary Payer Code. Source: V2_MDCR_CLM_LINE_PRFNL.CLM_PRMRY_PYR_CD
   * (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRMRY-PYR-CD">CLM-PRMRY-PYR-CD
   * Extension</a>
   */
  public static final String EXT_CLM_PRMRY_PYR_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRMRY-PYR-CD";

  /**
   * System URL for the BFD/BlueButton Claim Primary Payer Code System. Used for the coding in the
   * CLM-PRMRY-PYR-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRMRY-PYR-CD">CodeSystem</a>
   */
  public static final String SYS_CLM_PRMRY_PYR_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRMRY-PYR-CD";

  /**
   * Extension URL for Claim Processing Indicator Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM-PRCSG-IND-CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRCSG-IND-CD">CLM-PRCSG-IND-CD
   * Extension</a>
   */
  public static final String EXT_CLM_PRCSG_IND_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRCSG-IND-CD";

  /**
   * System URL for the BFD/BlueButton Claim Processing Indicator Code System. Used for the coding
   * in the CLM-PRCSG-IND-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRCSG-IND-CD">CLM-PRCSG-IND-CD
   * CodeSystem</a>
   */
  public static final String SYS_CLM_PRCSG_IND_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRCSG-IND-CD";

  /**
   * Extension URL for Carrier Line Miles/Time/Units/Services (MTUS) Indicator Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_MTUS_IND_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-MTUS-IND-CD">CLM-MTUS-IND-CD
   * Extension</a>
   */
  public static final String EXT_CLM_MTUS_IND_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-MTUS-IND-CD";

  /**
   * System URL for the BFD/BlueButton Carrier Line Miles/Time/Units/Services (MTUS) Indicator Code
   * System. Used for the coding in the CLM-MTUS-IND-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-MTUS-IND-CD">CLM-MTUS-IND-CD
   * CodeSystem</a>
   */
  public static final String SYS_CLM_MTUS_IND_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-MTUS-IND-CD";

  /**
   * Extension URL for Claim Provider Specialty Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_PRVDR_SPCLTY_CD (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRVDR-SPCLTY-CD">CLM-PRVDR-SPCLTY-CD
   * Extension</a>
   */
  public static final String EXT_CLM_PRVDR_SPCLTY_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRVDR-SPCLTY-CD";

  /**
   * System URL for the BFD/BlueButton Claim Provider Specialty Code System. Used for the coding in
   * the CLM-PRVDR-SPCLTY-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRVDR-SPCLTY-CD">CLM-PRVDR-SPCLTY-CD
   * CodeSystem</a>
   */
  public static final String SYS_CLM_PRVDR_SPCLTY_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRVDR-SPCLTY-CD";

  /**
   * Extension URL for Claim Line Professional MTUS Count. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_LINE_PRFNL_MTUS_CNT (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-LINE-PRFNL-MTUS-CNT">Extension</a>
   */
  public static final String EXT_CLM_LINE_PRFNL_MTUS_CNT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-LINE-PRFNL-MTUS-CNT";

  /** Blue Button structure definition - provider type code. */
  public static final String EXT_PROVIDER_TYPE_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRVDR-TYPE-CD";

  /** Blue Button code system - provider type code. */
  public static final String SYS_PROVIDER_TYPE_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PRVDR-TYPE-CD";

  /**
   * Extension URL for Claim Service Deductible Code. Source:
   * V2_MDCR_CLM_LINE_PRFNL.CLM_SRVC_DDCTBL_SW (from v2_mdcr_clm_line_prfnl) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-SRVC-DDCTBL-SW">CLM-SRVC-DDCTBL-SW
   * Extension</a>
   */
  public static final String EXT_CLM_SRVC_DDCTBL_SW_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-SRVC-DDCTBL-SW";

  /**
   * System URL for the BFD/BlueButton Claim Service Deductible Code System. Used for the coding in
   * the CLM-SRVC-DDCTBL-SW extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-SRVC-DDCTBL-SW">CLM-SRVC-DDCTBL-SW
   * CodeSystem</a>
   */
  public static final String SYS_CLM_SRVC_DDCTBL_SW =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-SRVC-DDCTBL-SW";

  /**
   * Extension URL for BFD Low Income Subsidy Part D Premium Percentage. Source:
   * V2_MDCR_BENE_CMBND_LIS.BENE_CMBND_DEEMD_PRM_PCT (from v2_mdcr_bene_cmbnd_lis) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-PRM-PCT">BENE-CMBND-DEEMD-PRM-PCT
   * Extension</a>
   */
  public static final String EXT_BENE_CMBND_DEEMD_PRM_PCT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-PRM-PCT";

  /**
   * Extension URL for BFD Low Income Subsidy Part D Premium Percentage. Source:
   * V2_MDCR_BENE_CMBND_LIS.BENE_CMBND_DEEMD_IND (from v2_mdcr_bene_cmbnd_lis) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-IND">BENE-CMBND-DEEMD-IND
   * Extension</a>
   */
  public static final String EXT_BENE_CMBND_DEEMD_IND =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-CMBND-DEEMD-IND";

  /**
   * Extension URL for BFD Medicare Current Entitlement Reason Code. Source:
   * V2_BENE_MDCR_ENTLMT_RSN.BENE_MDCR_ENTLMT_RSN_CD (from v2_mdcr_bene_mdcr_entlmt_rsn) <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-ENTLMT-RSN-CD">BENE-MDCR-ENTLMT-RSN-CD
   * Extension</a>
   */
  public static final String EXT_BENE_MDCR_ENTLMT_RSN_CD_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-MDCR-ENTLMT-RSN-CD";

  /**
   * Extension URL for BFD ESRD (End-Stage Renal Disease) Status Indicator. Derived from
   * BENE_MDCR_STUS_CD. <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ESRD-STUS-ID">BENE-ESRD-STUS-ID
   * Extension</a>
   */
  public static final String EXT_BENE_ESRD_STUS_ID_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-ESRD-STUS-ID";

  /**
   * Extension URL for BFD Disability Status Indicator. Derived from BENE_MDCR_STUS_CD. <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-DSBLD-STUS-ID">BENE-DSBLD-STUS-ID
   * Extension</a>
   */
  public static final String EXT_BENE_DSBLD_STUS_ID_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-DSBLD-STUS-ID";

  /**
   * Extension URL for Prior Auth Date Added. Source: PRAUC.PA-DT-ADDED <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DT-ADDED">PA-DT-ADDED
   * Extension</a>
   */
  public static final String EXT_PA_DT_ADDED_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DT-ADDED";

  /**
   * Extension URL for Prior Auth Date Updated. Source: PRAUC.PA-DT-UPDATED <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DT-UPDATED">PA-DT-UPDATED
   * Extension</a>
   */
  public static final String EXT_PA_DT_UPDATED_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DT-UPDATED";

  /**
   * Extension URL for Prior Auth Request Submit Date. Source: PRAUC.PA-REQ-SUB-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-REQ-SUB-DT">PA-REQ-SUB-DT
   * Extension</a>
   */
  public static final String EXT_PA_REQ_SUB_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-REQ-SUB-DT";

  /**
   * Extension URL for Prior Auth Request Received Date. Source: PRAUC.PA-REQ-REC-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-REQ-REC-DT">PA-REQ-REC-DT
   * Extension</a>
   */
  public static final String EXT_PA_REQ_REC_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-REQ-REC-DT";

  /**
   * Extension URL for Prior Auth Decision Date. Source: PRAUC.PA-DECISION-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION-DT">PA-DECISION-DT
   * Extension</a>
   */
  public static final String EXT_PA_DECISION_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION-DT";

  /**
   * Extension URL for Prior Auth Decision Expired Date. Source: PRAUC.PA-DECISION-EXP-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION-EXP-DT">PA-DECISION-EXP-DT
   * Extension</a>
   */
  public static final String EXT_PA_DECISION_EXP_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION-EXP-DT";

  /**
   * Extension URL for Prior Auth Number of Services Count. Source: PRAUC.SERVICE-CNTS <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/SERVICE-CNTS">SERVICE-CNTS
   * Extension</a>
   */
  public static final String EXT_PA_SERVICE_CNTS_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/SERVICE-CNTS";

  /**
   * Extension URL for Prior Auth MR Count Indicator. Source: PRAUC.MR-COUNT-IND <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-IND">MR-COUNT-IND
   * Extension</a>
   */
  public static final String EXT_PA_MR_COUNT_INDICATOR_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-IND";

  /**
   * Extension URL for Prior Auth MR Count Start Date. Source: PRAUC.MR-COUNT-ST-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-ST-DT">MR-COUNT-ST-DT
   * Extension</a>
   */
  public static final String EXT_MR_COUNT_ST_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-ST-DT";

  /**
   * Extension URL for Prior Auth MR Count End Date. Source: PRAUC.MR-COUNT-END-DT <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-END-DT">MR-COUNT-END-DT
   * Extension</a>
   */
  public static final String EXT_MR_COUNT_END_DT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/MR-COUNT-END-DT";

  /**
   * Extension URL for Prior Auth RRB Exclude Indicator. Source: PRAUC.RRB-EXCL-IND <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/RRB-EXCL-IND">RRB-EXCL-IND
   * Extension</a>
   */
  public static final String EXT_RRB_EXCL_IND_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/RRB-EXCL-IND";

  /**
   * Extension URL for Prior Auth Servicing or Rendering Status. Source: PRAUC.SVC-RENDER-ST <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/SVC-RENDER-ST">SVC-RENDER-ST
   * Extension</a>
   */
  public static final String EXT_SVC_RENDER_ST_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/SVC-RENDER-ST";

  /**
   * Extension URL for Prior Auth Decision. Source: PRAUC.PA-DECISION <a
   * href="https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION">PA-DECISION
   * Extension</a>
   */
  public static final String EXT_PA_DECISION_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PA-DECISION";

  /** Extension URL for Prior Auth Reason Code 1. Source: PRAUC.PR_REASON_CODE_1. */
  public static final String EXT_PR_REASON_CODE_1_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/PR-REASON-CODE-1";

  /**
   * System URL for the BFD/BlueButton Prior Auth Decision Code system. Used for the coding in the
   * PA-DECISION extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/PA-DECISION">PA-DECISION CodeSystem</a>
   */
  public static final String SYS_PA_DECISION =
      "https://bluebutton.cms.gov/fhir/CodeSystem/PA-DECISION";

  /**
   * System URL for the BFD/BlueButton Medicare Status Code system. Used for the coding in the
   * BENE-MDCR-STUS-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-STUS-CD">BENE-MDCR-STUS-CD
   * CodeSystem</a>
   */
  public static final String SYS_BENE_MDCR_STUS_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-STUS-CD";

  /**
   * System URL for the BFD/BlueButton Beneficiary Buy-In Code system. Used for the coding in the
   * BENE-BUYIN-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-BUYIN-CD">BENE-BUYIN-CD CodeSystem</a>
   */
  public static final String SYS_BENE_BUYIN_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-BUYIN-CD";

  /**
   * System URL for the BFD/BlueButton Medicare Entitlement Status Code system. Used for the coding
   * in the BENE-MDCR-ENTLMT-STUS-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-ENTLMT-STUS-CD">BENE-MDCR-ENTLMT-STUS-CD
   * CodeSystem</a>
   */
  public static final String SYS_BENE_MDCR_ENTLMT_STUS_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-ENTLMT-STUS-CD";

  /**
   * System URL for the BFD/BlueButton Coverage Type Code system. Used for the coding in the
   * BENE-CVRG-TYPE-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-CVRG-TYPE-CD">BENE-CVRG-TYPE-CD
   * CodeSystem</a>
   */
  public static final String SYS_CVRG_TYPE_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-CVRG-TYPE-CD";

  /**
   * System URL for the BFD/BlueButton Beneficiary Enrollment Reason Code system. Used for the
   * coding in the BENE-ENRLMT-RSN-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ENRLMT-RSN-CD">BENE-ENRLMT-RSN-CD
   * CodeSystem</a>
   */
  public static final String SYS_BENE_ENRLMT_RSN_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ENRLMT-RSN-CD";

  /**
   * System URL for the BFD/BlueButton Medicare Current Entitlement Reason Code system. Used for the
   * coding in the BENE-MDCR-ENTLMT-RSN-CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-ENTLMT-RSN-CD">BENE-MDCR-ENTLMT-RSN-CD
   * CodeSystem</a>
   */
  public static final String SYS_BENE_MDCR_ENTLMT_RSN_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-MDCR-ENTLMT-RSN-CD";

  /**
   * System URL for the BFD/BlueButton ESRD (End-Stage Renal Disease) Status Indicator system. Used
   * for the coding in the BENE-ESRD-STUS-ID extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ESRD-STUS-ID">BENE-ESRD-STUS-ID
   * CodeSystem</a>
   */
  public static final String SYS_BENE_ESRD_STUS_ID =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-ESRD-STUS-ID";

  /**
   * System URL for the BFD/BlueButton Disability Status Indicator system. Used for the coding in
   * the BENE-DSBLD-STUS-ID extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/BENE-DSBLD-STUS-ID">BENE-DSBLD-STUS-ID
   * CodeSystem</a>
   */
  public static final String SYS_BENE_DSBLD_STUS_ID =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-DSBLD-STUS-ID";

  /**
   * System URL for Claim Related Condition Code system. Used for the coding in the
   * SYS_CLM_RLT_COND_CD extension. <a
   * href="https://bluebutton.cms.gov/fhir/CodeSystem/CLM-RLT-COND-CD">CLM-RLT-COND-CD"
   * CodeSystem</a>
   */
  public static final String SYS_CLM_RLT_COND_CD =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-RLT-COND-CD";

  // Hl7

  /** HL7 - US Core Organization Profile. */
  public static final String PROFILE_US_CORE_ORGANIZATION_7_0_0 =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-organization|7.0.0";

  /** HL7 - US Core Organization Profile. */
  public static final String PROFILE_US_CORE_ORGANIZATION =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-organization";

  /** HL7 - US Core Practitioner Profile. */
  public static final String PROFILE_US_CORE_PRACTITIONER_7_0_0 =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-practitioner|7.0.0";

  /** HL7 - IDI Match Bundle Profile. */
  public static final String PROFILE_IDENTITY_MATCHING =
      "http://hl7.org/fhir/us/identity-matching/StructureDefinition/idi-match-bundle";

  /** The URL for your adjudication status code system. */
  public static final String SYS_ADJUDICATION_STATUS =
      "https://bluebutton.cms.gov/fhir/CodeSystem/Adjudication-Status";

  // Hl7 Code Systems

  /**
   * <a href="https://terminology.hl7.org/1.0.0/CodeSystem-v3-NullFlavor.html">Hl7 Null Flavor.</a>
   */
  public static final String HL7_NULL_FLAVOR =
      "http://terminology.hl7.org/CodeSystem/v3-NullFlavor";

  /** <a href="https://terminology.hl7.org/2.1.0/CodeSystem-v2-0203.html">Hl7 Identifier.</a> */
  public static final String HL7_IDENTIFIER = "http://terminology.hl7.org/CodeSystem/v2-0203";

  /** HL7 - Claim Type Codes. */
  public static final String HL7_CLAIM_TYPE = "http://terminology.hl7.org/CodeSystem/claim-type";

  /** HL7 - Example Diagnosis Type Codes. */
  public static final String HL7_DIAGNOSIS_TYPE =
      "http://terminology.hl7.org/CodeSystem/ex-diagnosistype";

  /** HL7 - Example Related Claim Relationship Codes. */
  public static final String HL7_EX_RELATED_CLAIM_RELATIONSHIP =
      "http://terminology.hl7.org/CodeSystem/ex-relatedclaimrelationship";

  /** HL7 - Claim Information Category Codes. */
  public static final String HL7_CLAIM_INFORMATION =
      "http://terminology.hl7.org/CodeSystem/claiminformationcategory";

  /** HL7 - DataAbsentReason. */
  public static final String HL7_DATA_ABSENT =
      "http://terminology.hl7.org/CodeSystem/data-absent-reason";

  /** HL7 - Adjudication Value Codes. */
  public static final String HL7_ADJUDICATION =
      "http://terminology.hl7.org/CodeSystem/adjudication";

  /** HL7 - code system for a kind of act. */
  public static final String SAMHSA_ACT_CODE_SYSTEM_URL =
      "http://terminology.hl7.org/CodeSystem/v3-ActCode";

  /**
   * <a href="http://hl7.org/fhir/extensions/StructureDefinition-data-absent-reason.html">HL7
   * Structure Definition Data Absent Reason.</a>
   */
  public static final String HL7_STRUCTURE_DEFINITION_DATA_ABSENT =
      "http://hl7.org/fhir/StructureDefinition/data-absent-reason";

  // US Core
  /**
   * <a href="https://hl7.org/fhir/us/core/STU7/StructureDefinition-us-core-ethnicity.html">US Core
   * Ethnicity.</a>
   */
  public static final String US_CORE_ETHNICITY =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-ethnicity";

  /**
   * <a href="https://hl7.org/fhir/us/core/STU7/StructureDefinition-us-core-race.html">US Core
   * Race.</a>
   */
  public static final String US_CORE_RACE =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-race";

  /**
   * <a href="https://hl7.org/fhir/us/core/STU7/StructureDefinition-us-core-sex.html">US Core
   * Sex.</a>
   */
  public static final String US_CORE_SEX =
      "http://hl7.org/fhir/us/core/StructureDefinition/us-core-sex";

  // Carin Blue Button

  /** CARIN Blue Button - Practitioner. */
  public static final String PROFILE_CARIN_BB_PRACTITIONER_2_2_0 =
      "http://hl7.org/fhir/us/carin-bb/StructureDefinition/C4BB-Practitioner|2.2.0";

  /** CARIN Blue Button - Institutional Claim SubType Code System. */
  public static final String CARIN_CLAIM_SUBTYPE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBInstitutionalClaimSubType";

  /** CARIN Blue Button - Identifier Type Code System. */
  public static final String CARIN_CODE_SYSTEM_IDENTIFIER_TYPE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBIdentifierType";

  /** CARIN Blue Button - Claim Procedure Type Code System. */
  public static final String CARIN_CODE_SYSTEM_CLAIM_PROCEDURE_TYPE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBClaimProcedureType";

  /** CMS - Present on Admission Indicator. */
  public static final String POA_CODING =
      "https://www.cms.gov/Medicare/Medicare-Fee-for-Service-Payment/HospitalAcqCond/Coding";

  /** CARIN Blue Button - Claim Diagnosis Type Code System. */
  public static final String CARIN_CODE_SYSTEM_DIAGNOSIS_TYPE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBClaimDiagnosisType";

  /** CARIN Blue Button - Supporting Info Type Code System. */
  public static final String CARIN_CODE_SYSTEM_SUPPORTING_INFO_TYPE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBSupportingInfoType";

  /** CARIN Blue Button - Adjudication Discriminator Code System. */
  public static final String CARIN_CODE_SYSTEM_ADJUDICATION_DISCRIMINATOR =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBAdjudicationDiscriminator";

  /** CARIN Blue Button - Adjudication Code System. */
  public static final String CARIN_CODE_SYSTEM_ADJUDICATION =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBAdjudication";

  /** CARIN Blue Button - Claim Care Team Role Code System. */
  public static final String CARIN_CODE_SYSTEM_CLAIM_CARE_TEAM_ROLE =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBClaimCareTeamRole";

  /** HL7 THO - Claim Care Team Role Code System. */
  public static final String HL7_THO_CLAIM_CARE_TEAM_ROLE =
      "http://terminology.hl7.org/CodeSystem/claimcareteamrole";

  /** CARIN Blue Button - C4BB Payer Adjudication Status. */
  public static final String CARIN_CODE_SYSTEM_PAYER_ADJUDICATION_STATUS =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBPayerAdjudicationStatus";

  // CMS Blue Button
  /** Blue Button code system - Code system for clm type cd. */
  public static final String BLUE_BUTTON_CLAIM_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-TYPE-CD";

  /** Blue Button code system - Code system for clm type. */
  public static final String BLUEBUTTON_CLAIM_TYPE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-TYPE";

  // CMS Blue Button
  /** Blue Button code system - Code system for eob-type. */
  public static final String BLUE_BUTTON_EOB_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/EOB-TYPE";

  /** Blue Button code system - Brand Generic Code. */
  public static final String BLUE_BUTTON_GENERIC_BRAND_IND =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BRND-GNRC-CD";

  /** HL7 - National Council for Prescription Drug Programs Brand Generic Indicator. */
  public static final String HL7_GENERIC_BRAND_IND =
      "http://terminology.hl7.org/CodeSystem/NCPDPBrandGenericIndicator";

  /** Blue Button code system - Compound Code. */
  public static final String BLUE_BUTTON_CLAIM_COMPOUND_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-CMPND-CD";

  /** HL7 - National Council for Prescription Drug Programs Compound Code. */
  public static final String HL7_CLAIM_COMPOUND_CODE =
      "http://terminology.hl7.org/CodeSystem/NCPDPCompoundCode";

  /** HL7 - NCPDP Dispense As Written (DAW)/Product Selection Code. */
  public static final String HL7_CLAIM_DAW_PROD_SELECT_CODE =
      "http://terminology.hl7.org/CodeSystem/NCPDPDispensedAsWrittenOrProductSelectionCode";

  /** HL7 - National Council for Prescription Drug Programs Prescription Origin Code. */
  public static final String HL7_CLAIM_PRESCRIPTION_ORIGIN_CODE =
      "http://terminology.hl7.org/CodeSystem/NCPDPPrescriptionOriginCode";

  /** HL7 - Organization Type. */
  public static final String HL7_ORGANIZATION_TYPE =
      "http://terminology.hl7.org/CodeSystem/organization-type";

  /** Blue Button code system - Final Action Status. */
  public static final String BLUE_BUTTON_FINAL_ACTION_STATUS =
      "https://bluebutton.cms.gov/fhir/CodeSystem/Final-Action";

  /** Blue Button code system - System Type. */
  public static final String BLUE_BUTTON_SYSTEM_TYPE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/System-Type";

  /** Blue Button code system - adjudication. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_ADJUDICATION =
      "https://bluebutton.cms.gov/fhir/CodeSystem/Adjudication";

  /** Blue Button code system = claim payment denial code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_PAYMENT_DENIAL_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-CARR-PMT-DNL-CD";

  /** Blue Button code system - Carrier Claim Provider Assignment Indicator Switch. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_PROVIDER_ASSIGNMENT_INDICATOR_SWITCH =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-MDCR-PRFNL-PRVDR-ASGNMT-SW";

  /** Blue Button code system = claim adjustment type code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_ADJUSTMENT_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-ADJSTMT-TYPE-CD";

  /** Blue Button code system = claim status code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_AUDIT_TRAIL_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-AUDT-TRL-STUS-CD";

  /** Blue Button code system - Code system for claim paid status code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_PAID_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PD-STUS-CD";

  /** Blue Button identifier - claim control number. */
  public static final String BLUE_BUTTON_CLAIM_CONTROL_NUMBER =
      "https://bluebutton.cms.gov/identifiers/CLM-CNTL-NUM";

  /** Blue Button identifier - unique tracking number. */
  public static final String BLUE_BUTTON_UNIQUE_TRACKING_NUMBER =
      "https://bluebutton.cms.gov/identifiers/Unique-Tracking-Number";

  /** Blue Button identifier - internal control number or DCN. */
  public static final String BLUE_BUTTON_INTERNAL_CONTROL_NUMBER_OR_DCN =
      "https://bluebutton.cms.gov/identifiers/PA-ICN-DCN";

  /** Blue Button code system - claim query code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_QUERY_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-QUERY-CD";

  /** Blue Button code system - claim contractor number. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_CONTRACTOR_NUMBER =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-CNTRCTR-NUM";

  /** Blue Button code system - claim record type. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_RECORD_TYPE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-NRLN-RIC-CD";

  /** Blue Button code system - claim disposition code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_DISPOSITION_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-DISP-CD";

  /** Blue Button code system - part D claim format code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_FORMAT_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-SBMT-FRMT-CD";

  /** Blue Button code system - claim admission source code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_ADMISSION_SOURCE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-ADMSN-SRC-CD";

  /** Blue Button code system - patient status code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PATIENT_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-PTNT-STUS-CD";

  /** Blue Button code system - claim admission type code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_ADMISSION_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-ADMSN-TYPE-CD";

  /** Blue Button code system - supporting information. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_SUPPORTING_INFORMATION =
      "https://bluebutton.cms.gov/fhir/CodeSystem/Supporting-Information";

  /** Blue Button code system - primary payor code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PRIMARY_PAYOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-NCH-PRMRY-PYR-CD";

  /** Blue Button code system - MCO paid switch. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_MCO_PAID_SWITCH =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-MDCR-INSTNL-MCO-PD-SW";

  /** Blue Button code system - facility type code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_FACILITY_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BILL-FAC-TYPE-CD";

  /** Blue Button code system - bill classification code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_BILL_CLASSIFICATION_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BILL-CLSFCTN-CD";

  /** Blue Button code system - bill frequency code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_BILL_FREQUENCY_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BILL-FREQ-CD";

  /** Blue Button code system - revenue center code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_REVENUE_CENTER_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-REV-CNTR-CD";

  /** Blue Button code system - claim deductible coinsurance code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_DEDUCTIBLE_COINSURANCE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-DDCTBL-COINSRNC-CD";

  /** Blue Button code system - nonpayment reason code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_NONPAYMENT_REASON_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-MDCR-NPMT-RSN-CD";

  /** Blue Button code system - fiscal intermediary action code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_FISCAL_INTERMEDIARY_ACTION_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-FI-ACTN-CD";

  /** Blue Button code system - claim outpatient service type code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_OUTPATIENT_SERVICE_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-OP-SRVC-TYPE-CD";

  /** Blue Button code system - claim PPS indicator code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PPS_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PPS-IND-CD";

  /** Blue Button code system - benefit enhancement code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_BENEFIT_ENHANCEMENT_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BNFT-ENHNCMT-CD";

  /** Blue Button code system - benefit enhancement code switch. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_BENEFIT_ENHANCEMENT_CODE_SWITCH =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-BNFT-ENHNCMT-CD-SWITCH";

  /** Blue Button structure definition - discount indicator code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_REVENUE_DISCOUNT_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-REV-DSCNT-IND-CD";

  /** Blue Button code system - discount indicator code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_REVENUE_DISCOUNT_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-REV-DSCNT-IND-CD";

  /** Blue Button structure definition - otaf one indicator code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_OTAF_ONE_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-OTAF-ONE-IND-CD";

  /** Blue Button code system - otaf one indicator code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_OTAF_ONE_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-OTAF-ONE-IND-CD";

  /** Blue Button structure definition - package indicator code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_REVENUE_PACKAGE_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-REV-PACKG-IND-CD";

  /** Blue Button code system - otaf one indicator code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_REVENUE_PACKAGE_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-REV-PACKG-IND-CD";

  /** Blue Button structure definition - payment method code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_REVENUE_PAYMENT_METHOD_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-REV-PMT-MTHD-CD";

  /** Blue Button code system - payment method code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_REVENUE_PAYMENT_METHOD_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-REV-PMT-MTHD-CD";

  /** Blue Button structure definition - center status code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_REVENUE_CENTER_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-REV-CNTR-STUS-CD";

  /** Blue Button code system - center status code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_REVENUE_CENTER_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-REV-CNTR-STUS-CD";

  /** Blue Button code system - Claim LUPA Indicator Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_HHA_LUPA_INDICATOR_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-HHA-LUP-IND-CD";

  /** Blue Button code system - Claim Referral Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_HHA_REFERAL_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-HHA-RFRL-CD";

  /** Blue Button code system - Catastrophic Coverage Indicator Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CATASTROPHIC_COVERAGE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-CTSTRPHC-CVRG-IND-CD";

  /** Blue Button code system - Drug Coverage Status Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_DRUG_COVERAGE_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-DRUG-CVRG-STUS-CD";

  /** Blue Button code system - Claim Dispensing Status Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_DISPENSE_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-DSPNSNG-STUS-CD";

  /** Blue Button code system - Submission Clarification Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_SUBMISSION_CLARIFICATION_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-LTC-DSPNSNG-MTHD-CD";

  /** Blue Button code system - Pharmacy Service Type Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PHARMACY_SRVC_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PHRMCY-SRVC-TYPE-CD";

  /** Blue Button code system - Patient Residence Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PATIENT_RESIDENCE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-PTNT-RSDNC-CD";

  /** Blue Button code system - Prescription Origination Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_CLAIM_PRESCRIPTION_ORIGIN_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-LINE-RX-ORGN-CD";

  /** Blue Button code system - ANSI Group Code - Claim Adjustment Group Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_ANSI_GRP_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/ANSI-GRP-CD";

  /** Blue Button code system - ANSI Reason Code - Claim Adjustment Reason Code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_ANSI_RSN_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/ANSI-RSN-CD";

  /** Blue Button code system - dual status code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_DUAL_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-DUAL-STUS-CD";

  /** Blue Button structure definition - dual status code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_DUAL_STATUS_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-DUAL-STUS-CD";

  /** Blue Button code system - dual type code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_DUAL_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/BENE-DUAL-TYPE-CD";

  /** Blue Button structure definition - dual type code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_DUAL_TYPE_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/BENE-DUAL-TYPE-CD";

  /** Blue Button structure definition - medicaid state code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_MEDICAID_STATE_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/MEDICAID-STATE-CD";

  /** Blue Button structure definition - provider participating code. */
  public static final String BLUE_BUTTON_STRUCTURE_DEFINITION_PROVIDER_PARTICIPATING_CODE =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-RNDRG-PRVDR-PRTCPTG-CD";

  /** Blue Button code system - provider participating code. */
  public static final String BLUE_BUTTON_CODE_SYSTEM_PROVIDER_PARTICIPATING_CODE =
      "https://bluebutton.cms.gov/fhir/CodeSystem/CLM-RNDRG-PRVDR-PRTCPTG-CD";

  /** Blue Button code system - pin number. */
  public static final String BLUE_BUTTON_PIN_NUM = "https://bluebutton.cms.gov/identifiers/PIN-NUM";

  /** CMS ICD - ICD-9. */
  public static final String CMS_ICD_9_PROCEDURE = "http://www.cms.gov/Medicare/Coding/ICD9";

  /** CMS ICD - ICD-10. */
  public static final String CMS_ICD_10_PROCEDURE = "http://www.cms.gov/Medicare/Coding/ICD10";

  /** CMS - DRG Classification and Software. */
  public static final String CMS_MS_DRG =
      "https://www.cms.gov/Medicare/Medicare-Fee-for-Service-Payment/AcuteInpatientPPS/MS-DRG-Classifications-and-Software";

  /** CMS - HCPCS Code Sets. */
  public static final String CMS_HCPCS = "https://www.cms.gov/Medicare/Coding/HCPCSReleaseCodeSets";

  /** CARIN compound literal. */
  public static final String CARIN_COMPOUND_LITERAL =
      "http://hl7.org/fhir/us/carin-bb/CodeSystem/C4BBCompoundLiteral";

  /** CMS - HIPPS Code Sets. */
  public static final String CMS_HIPPS =
      "https://www.cms.gov/Medicare/Medicare-Fee-for-Service-Payment/ProspMedicareFeeSvcPmtGen/HIPPSCodes";

  // NUBC

  /** NUBC - patient discharge status. */
  public static final String NUBC_PATIENT_DISCHARGE_STATUS =
      "https://www.nubc.org/CodeSystem/PatDischargeStatus";

  /** NUBC - point of origin. */
  public static final String NUBC_POINT_OF_ORIGIN = "https://www.nubc.org/CodeSystem/PointOfOrigin";

  /** NUBC - type of admit or visit. */
  public static final String NUBC_TYPE_OF_ADMIT =
      "https://www.nubc.org/CodeSystem/PriorityTypeOfAdmitOrVisit";

  /** NUBC - type of bill. */
  public static final String NUBC_TYPE_OF_BILL = "https://www.nubc.org/CodeSystem/TypeOfBill";

  /** NUBC - revenue code. */
  public static final String NUBC_REVENUE_CODES = "https://www.nubc.org/CodeSystem/RevenueCodes";

  // Other

  /**
   * <a href="https://terminology.hl7.org/3.1.0/CodeSystem-CDCREC.html">CDC Race and Ethnicity.</a>
   */
  public static final String CDC_RACE_ETHNICITY = "urn:oid:2.16.840.1.113883.6.238";

  /**
   * <a href="https://terminology.hl7.org/NamingSystem-USEIN.html">United States Employee
   * Identification Number.</a>
   */
  public static final String US_EIN = "urn:oid:2.16.840.1.113883.4.4";

  /**
   * <a href="https://build.fhir.org/ig/HL7/US-Core/ValueSet-omb-race-category.html">OMB Race
   * categories.</a>
   */
  public static final String OMB_CATEGORY = "ombCategory";

  /**
   * <a href="https://terminology.hl7.org/6.2.0/CodeSystem-v3-ietf3066.html">IETF Language
   * Identification.</a>
   */
  public static final String IETF_LANGUAGE = "urn:ietf:bcp:47";

  /** <a href="https://terminology.hl7.org/6.2.0/NamingSystem-cmsMBI.html">CMS MBI.</a> */
  public static final String CMS_MBI = "http://hl7.org/fhir/sid/us-mbi";

  /** <a href="https://terminology.hl7.org/5.5.0/NamingSystem-ssn.html">US SSN.</a> */
  public static final String US_SSN = "http://hl7.org/fhir/sid/us-ssn";

  /** HL7 - US-NPI. */
  public static final String NPI = "http://hl7.org/fhir/sid/us-npi";

  /** HL7 - NDC. */
  public static final String NDC = "http://hl7.org/fhir/sid/ndc";

  /** HL7 - CCN. */
  public static final String CMS_CERTIFICATION_NUMBERS =
      "http://terminology.hl7.org/NamingSystem/CCN";

  /** HL7 - ICD-9. */
  public static final String ICD_9_CM_DIAGNOSIS = "http://hl7.org/fhir/sid/icd-9-cm";

  /** HL7 - ICD-10. */
  public static final String ICD_10_CM_DIAGNOSIS = "http://hl7.org/fhir/sid/icd-10-cm";

  /** units of measure. */
  public static final String UNITS_OF_MEASURE = "http://unitsofmeasure.org";

  /** AMA - CPT. */
  public static final String AMA_CPT = "http://www.ama-assn.org/go/cpt";

  /** X12 - claim adjustment reason code. */
  public static final String X12_CLAIM_ADJUSTMENT_REASON_CODES =
      "https://x12.org/codes/claim-adjustment-reason-codes";

  /** X12 - claim adjustment group code. */
  public static final String X12_CLAIM_ADJUSTMENT_GROUP_CODES =
      "https://x12.org/codes/claim-adjustment-group-codes";

  /** <a href="https://www.usps.com">USPS</a>. */
  public static final String USPS = "https://www.usps.com";

  /** LOINC. */
  public static final String LOINC = "http://loinc.org";

  /** CLIA. */
  public static final String CLIA = "http://terminology.hl7.org/NamingSystem/CLIA";

  /** NUCC provider taxonomy. */
  public static final String NUCC_PROVIDER_TAXONOMY = "http://nucc.org/provider-taxonomy";

  /** Provider ID qualifier code. */
  public static final String CMS_PRVDR_ID_QLFYR_CD =
      "http://bluebutton.cms.gov/fhir/CodeSystem/PRVDR-ID-QLFYR-CD";

  /** Provider generic ID number. */
  public static final String CMS_GENERIC_ID_NUM =
      "http://bluebutton.cms.gov/fhir/identifiers/GenericIdNum";

  /** CMS URL. */
  public static final String CMS_GOV = "https://cms.gov";

  /** US FIPS state codes system URL. */
  public static final String US_FIPS_STATE_CODES =
      "https://bluebutton.cms.gov/fhir/CodeSystem/US-FIPS-STATE-CODES";

  /** Claim line anesthesia unit count extension URL. */
  public static final String EXT_CLM_LINE_ANSTHSA_UNIT_CNT_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-LINE-ANSTHSA-UNIT-CNT";

  /** Claim Provider Tax Number. */
  public static final String EXT_CLM_RNDRG_PRVDR_TAX_NUM_URL =
      "https://bluebutton.cms.gov/fhir/StructureDefinition/CLM-PRVDR-TAX-NUM";

  /** Object Role code system URL. */
  public static final String OBJECT_ROLE = "http://terminology.hl7.org/CodeSystem/object-role";

  /** Resource Type code system URL. */
  public static final String RESOURCE_TYPE = "http://hl7.org/fhir/resource-types";

  /** Structure Definition URL for the FHIR AuditEvent resource. */
  public static final String AUDIT_EVENT_STRUCTURE_DEF =
      "http://hl7.org/fhir/StructureDefinition/AuditEvent";

  /** Code System URL for the FHIR AuditEvent lifecycle codes. */
  public static final String AUDIT_EVENT_LIFE_CYCLE_SYSTEM =
      "http://terminology.hl7.org/CodeSystem/iso-21089-lifecycle";

  /** Code System URN for AuditEvent subtype codes. */
  public static final String AUDIT_EVENT_SUBTYPE_SYSTEM = "urn:cms:hte";

  // region C4DIC

  /**
   * Code System URL for C4DIC Logo Extension URL <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Logo-extension">Extension:
   * C4DIC Logo </a>.
   */
  public static final String C4DIC_LOGO_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-Logo-extension";

  /**
   * URL for C4DIC Logo <a href="https://www.hhs.gov/sites/default/files/logo-white-lg.png">C4DIC
   * Logo </a>.
   */
  public static final String C4DIC_LOGO_URL =
      "https://www.hhs.gov/sites/default/files/logo-white-lg.png";

  /**
   * Code System URL for C4DIC Color Palette extension <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-ColorPalette-extension">Extension:
   * C4DIC Color Palette</a>.
   */
  public static final String C4DIC_COLOR_PALETTE_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-ColorPalette-extension";

  /**
   * Code System URL for C4DIC Foreground Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-ForegroundColor-extension">Extension:
   * C4DIC Foreground Color</a>.
   */
  public static final String C4DIC_FOREGROUNDCOLOR_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-ForegroundColor-extension";

  /**
   * Code System for C4DIC color palette extension <a
   * href="http://terminology.hl7.org/CodeSystem/IECColourManagement">Extension: C4DIC color palette
   * extension</a>.
   */
  public static final String C4DIC_COLORS_CODE_SYSTEM =
      "http://terminology.hl7.org/CodeSystem/IECColourManagement";

  /**
   * Value for C4DIC Foreground Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-ForegroundColor-extension">Extension:
   * C4DIC Foreground Color</a>.
   */
  public static final String C4DIC_FOREGROUNDCOLOR = "#F4FEFF";

  /**
   * Code System URL for C4DIC Background Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-BackgroundColor-extension">Extension:
   * C4DIC Background Color</a>.
   */
  public static final String C4DIC_BACKGROUNDCOLOR_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-BackgroundColor-extension";

  /**
   * Value for C4DIC Background Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-BackgroundColor-extension">Extension:
   * C4DIC Background Color</a>.
   */
  public static final String C4DIC_BACKGROUNDCOLOR = "#092E86";

  /**
   * Code System URL for C4DIC Highlight Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-HighlightColor-extension">Extension:
   * C4DIC Highlight Color</a>.
   */
  public static final String C4DIC_HIGHLIGHTCOLOR_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-HighlightColor-extension";

  /**
   * Value for C4DIC Highlight Color <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-HighlightColor-extension">Extension:
   * C4DIC Highlight Color</a>.
   */
  public static final String C4DIC_HIGHLIGHTCOLOR = "#335097";

  /**
   * Code System URL for C4DIC Additional Insurance Card Information Extension URL <a
   * href="http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-AdditionalCardInformation-extension">Extension:
   * C4DIC Additional Insurance Card Information </a>.
   */
  public static final String C4DIC_ADD_INFO_EXT_URL =
      "http://hl7.org/fhir/us/insurance-card/StructureDefinition/C4DIC-AdditionalCardInformation-extension";

  // endregion
}
