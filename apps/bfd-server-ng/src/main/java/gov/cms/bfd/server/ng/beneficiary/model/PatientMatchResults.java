package gov.cms.bfd.server.ng.beneficiary.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Represents the collection of results of a patient match attempt.
 *
 * @param results the list of match attempts and those that matched
 */
public record PatientMatchResults(List<PatientMatchResult> results) {

  /**
   * The count of combinations that were attempted to be counted.
   *
   * @return Integer
   */
  public Integer combinationCount() {
    return Optional.ofNullable(results())
        .filter(r -> !r.isEmpty())
        .map(List::getFirst)
        .map(PatientMatchResult::combinations)
        .map(List::size)
        .orElse(0);
  }

  /**
   * If any match result has a match.
   *
   * @return boolean
   */
  public boolean matched() {
    return Optional.ofNullable(results())
        .filter(r -> !r.isEmpty())
        .map(List::getFirst)
        .flatMap(PatientMatchResult::matchedBeneficiary)
        .isPresent();
  }

  /**
   * List of all beneficiaries matched in the collection of attempts.
   *
   * @return List
   */
  public List<Beneficiary> beneficiaries() {
    return Optional.ofNullable(results()).stream()
        .flatMap(List::stream)
        .filter(Objects::nonNull)
        .map(PatientMatchResult::matchedBeneficiary)
        .flatMap(Optional::stream)
        .toList();
  }
}
