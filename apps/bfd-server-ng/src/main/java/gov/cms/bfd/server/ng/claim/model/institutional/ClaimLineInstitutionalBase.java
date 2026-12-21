package gov.cms.bfd.server.ng.claim.model.institutional;

import gov.cms.bfd.server.ng.claim.model.common.ClaimLineBase;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineHcpcsCode;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineHcpcsModifierCode;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineNdc;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineNdcQuantity;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineRevenueCenterCode;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineServiceUnitQuantity;
import gov.cms.bfd.server.ng.claim.model.common.RenderingCareTeamLine;
import gov.cms.bfd.server.ng.converter.NonZeroIntConverter;
import gov.cms.bfd.server.ng.input.ClaimFilterOptions;
import gov.cms.bfd.server.ng.util.DateUtil;
import gov.cms.bfd.server.ng.util.FhirUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embedded;
import jakarta.persistence.MappedSuperclass;
import java.time.LocalDate;
import java.util.Optional;
import lombok.Getter;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateType;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.hl7.fhir.r4.model.Period;

/** Institutional claim line table. */
@Getter
@MappedSuperclass
public abstract class ClaimLineInstitutionalBase implements ClaimLineBase {

  @Convert(converter = NonZeroIntConverter.class)
  @Column(name = "clm_line_num", insertable = false, updatable = false)
  private Optional<Integer> claimLineNumber;

  @Column(name = "clm_line_rev_ctr_cd")
  private Optional<ClaimLineRevenueCenterCode> revenueCenterCode;

  @Column(name = "clm_line_from_dt")
  private Optional<LocalDate> fromDate;

  @Column(name = "clm_line_instnl_rev_ctr_dt")
  private Optional<LocalDate> revenueCenterDate;

  @Column(name = "clm_line_thru_dt")
  private Optional<LocalDate> thruDate;

  @Embedded private HippsCode hippsCode;
  @Embedded private ClaimLineHcpcsCode hcpcsCode;
  @Embedded private ClaimLineNdcQuantity ndcQuantity;
  @Embedded private ClaimLineServiceUnitQuantity serviceUnitQuantity;
  @Embedded private ClaimLineHcpcsModifierCode hcpcsModifierCode;
  @Embedded private RenderingCareTeamLine claimLineRenderingProvider;

  // region Hook methods

  protected void addAdjudication(ExplanationOfBenefit.ItemComponent line) {
    // no-op, because Basis profiles do not have adjudications
  }

  protected void addRevenue(ExplanationOfBenefit.ItemComponent line) {
    // no-op, only CMS adds revenue
  }

  protected void addExtensions(ExplanationOfBenefit.ItemComponent line) {
    // no-op, only CMS adds extensions
  }

  // endregion

  @Override
  public Optional<RenderingCareTeamLine> getClaimLineRenderingProvider() {
    return Optional.of(claimLineRenderingProvider);
  }

  @Override
  public Optional<ExplanationOfBenefit.ItemComponent> toFhirItemComponent(
      ClaimFilterOptions options) {
    if (claimLineNumber.isEmpty()) {
      return Optional.empty();
    }
    var line = new ExplanationOfBenefit.ItemComponent();
    line.setSequence(claimLineNumber.get());

    var productOrService = new CodeableConcept();
    hcpcsCode.toFhir().ifPresent(productOrService::addCoding);
    getHippsCode().toFhir().ifPresent(productOrService::addCoding);

    line.setProductOrService(FhirUtil.checkDataAbsent(productOrService));
    ndcQuantity.toFhirDetail().ifPresent(line::addDetail);
    line.setQuantity(serviceUnitQuantity.toFhir());

    addRevenue(line);

    line.addModifier(hcpcsModifierCode.toFhir());
    thruDate.ifPresentOrElse(
        thru -> {
          var period = new Period();
          getRevenueCenterDate().ifPresent(d -> period.setStartElement(DateUtil.toFhirDate(d)));
          fromDate.ifPresent(d -> period.setStartElement(DateUtil.toFhirDate(d)));
          period.setEndElement(DateUtil.toFhirDate(thru));
          line.setServiced(period);
        },
        () -> {
          getRevenueCenterDate().ifPresent(d -> line.setServiced(new DateType(DateUtil.toDate(d))));
          fromDate.ifPresent(d -> line.setServiced(new DateType(DateUtil.toDate(d))));
        });

    addAdjudication(line);
    addExtensions(line);

    return Optional.of(line);
  }

  @Override
  public Optional<String> getClaimLineDiagnosisCode() {
    return Optional.empty();
  }

  @Override
  public Optional<ClaimLineHcpcsCode> getClaimLineHcpcsCode() {
    return Optional.of(getHcpcsCode());
  }

  @Override
  public Optional<ClaimLineNdc> getClaimLineNdc() {
    return Optional.of(getNdcQuantity().getClaimLineNdc());
  }
}
