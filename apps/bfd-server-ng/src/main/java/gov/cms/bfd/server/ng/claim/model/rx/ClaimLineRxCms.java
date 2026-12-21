package gov.cms.bfd.server.ng.claim.model.rx;

import gov.cms.bfd.server.ng.claim.model.common.ClaimLineBase;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineHcpcsCode;
import gov.cms.bfd.server.ng.claim.model.common.ClaimLineNdc;
import gov.cms.bfd.server.ng.claim.model.common.RenderingCareTeamLine;
import gov.cms.bfd.server.ng.claim.model.common.SupportingInfoFactory;
import gov.cms.bfd.server.ng.input.ClaimFilterOptions;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Getter;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;

/** The Claim Line for a Rx claim in the CMS profile. */
@Getter
@Embeddable
public class ClaimLineRxCms implements ClaimLineBase {

  @Embedded private ClaimLineRx claimLine; // Composition over inheritance :nod:
  @Embedded private ClaimLineAdjudicationRx adjudicationCharge;
  @Embedded private ClaimLineSupportingInfoRxCms claimRxSupportingInfoCms;

  @Override
  public List<ExplanationOfBenefit.SupportingInformationComponent> toFhirSupportingInfo(
      SupportingInfoFactory supportingInfoFactory) {
    var supportingInfo = new ArrayList<ExplanationOfBenefit.SupportingInformationComponent>();
    supportingInfo.addAll(claimLine.toFhirSupportingInfo(supportingInfoFactory));
    supportingInfo.addAll(claimRxSupportingInfoCms.toFhir(supportingInfoFactory));
    return supportingInfo;
  }

  @Override
  public Optional<ExplanationOfBenefit.ItemComponent> toFhirItemComponent(
      ClaimFilterOptions options) {
    var line = claimLine.toFhirItemComponent(options);
    line.ifPresent(
        adjudication ->
            adjudicationCharge.toFhirAdjudication().forEach(adjudication::addAdjudication));
    return line;
  }

  @Override
  public Optional<String> getClaimLineDiagnosisCode() {
    return Optional.empty();
  }

  @Override
  public Optional<ClaimLineHcpcsCode> getClaimLineHcpcsCode() {
    return Optional.empty();
  }

  @Override
  public Optional<RenderingCareTeamLine> getClaimLineRenderingProvider() {
    return Optional.empty();
  }

  @Override
  public Optional<Integer> getClaimLineNumber() {
    return Optional.empty();
  }

  @Override
  public Optional<ClaimLineNdc> getClaimLineNdc() {
    return getClaimLine().getClaimLineNdc();
  }
}
