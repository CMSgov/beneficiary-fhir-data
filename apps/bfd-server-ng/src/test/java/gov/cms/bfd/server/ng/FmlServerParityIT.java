package gov.cms.bfd.server.ng;

import static org.junit.jupiter.api.Assertions.fail;

import ca.uhn.fhir.context.FhirContext;
import com.deblock.jsondiff.DiffGenerator;
import com.deblock.jsondiff.matcher.CompositeJsonMatcher;
import com.deblock.jsondiff.matcher.LenientJsonArrayPartialMatcher;
import com.deblock.jsondiff.matcher.StrictJsonObjectPartialMatcher;
import com.deblock.jsondiff.matcher.StrictPrimitivePartialMatcher;
import gov.cms.bfd.server.ng.testUtil.EobSnapshotCanonicalizer;
import gov.cms.bfd.server.ng.testUtil.JsonDiffFormatter;
import gov.cms.bfd.server.ng.testUtil.JsonSnapshotSerializer;
import gov.cms.bfd.server.ng.testUtil.SamhsaCertType;
import gov.cms.bfd.server.ng.testUtil.SortingNodeFactory;
import gov.cms.bfd.server.ng.util.CertificateUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.hl7.fhir.r4.model.ExplanationOfBenefit;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compares the EOBs returned by the server against the FML output for the same synthetic claims.
 * Run with {@code just fml-server-parity}, or enable with {@code -Dits.fml.parity=true} and
 * optionally {@code -Dits.fml.claim.id=<id>} to compare a single claim in synthetic data.
 */
@EnabledIfSystemProperty(named = "its.fml.parity", matches = "true")
class FmlServerParityIT extends IntegrationTestBase {
  private static final Path FML_DIR =
      Path.of(System.getProperty("its.fml.input.dir", "../bfd-model-idr/out/claims"));
  private static final String CLAIM_ID = System.getProperty("its.fml.claim.id");
  private static final String FML_FILE = "fml-eob.json";
  private static final ObjectWriter WRITER =
      JsonMapper.builder()
          .nodeFactory(new SortingNodeFactory())
          .build()
          .writerWithDefaultPrettyPrinter();
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static List<String> claimIds() throws IOException {
    // fml-transform writes each claim to a directory named after its claim id so we grab it here
    try (var dirs = Files.list(FML_DIR)) {
      return dirs.filter(dir -> Files.exists(dir.resolve(FML_FILE)))
          .map(dir -> dir.getFileName().toString())
          .filter(id -> CLAIM_ID == null || CLAIM_ID.equals(id))
          .sorted()
          .toList();
    }
  }

  @ParameterizedTest
  @MethodSource("claimIds")
  void eobMatchesFmlOutput(String claimId) throws IOException {
    var claimDir = FML_DIR.resolve(claimId);

    var serverEob =
        getFhirClient()
            .read()
            .resource(ExplanationOfBenefit.class)
            .withId(claimId)
            .withAdditionalHeader("IncludeTaxNumbers", "true")
            .withAdditionalHeader(
                CertificateUtil.LEAF_CERT_HEADER, SamhsaCertType.SAMHSA_ALLOWED_CERT.getCertValue())
            .execute();

    var fmlEob =
        FhirContext.forR4Cached()
            .newJsonParser()
            .parseResource(
                ExplanationOfBenefit.class, Files.readString(claimDir.resolve(FML_FILE)));

    var serverJson = canonicalize(serverEob);
    var fmlJson = canonicalize(fmlEob);

    var formattedDiff =
        JsonDiffFormatter.format(
            DiffGenerator.diff(
                fmlJson,
                serverJson,
                new CompositeJsonMatcher(
                    new LenientJsonArrayPartialMatcher(),
                    new StrictJsonObjectPartialMatcher(),
                    new StrictPrimitivePartialMatcher())));

    // Save the results next to the FML output so they can be opened in a diff tool.
    Files.writeString(claimDir.resolve("server-canonical.json"), serverJson);
    Files.writeString(claimDir.resolve("fml-canonical.json"), fmlJson);
    Files.writeString(claimDir.resolve("fml-server-parity.patch"), formattedDiff.patch());

    if (!fmlJson.equals(serverJson)) {
      fail(
          "EOB "
              + claimId
              + " does not match the FML output. See "
              + claimDir.resolve("fml-server-parity.patch"));
    }
  }

  /**
   * Formats the FML EOB the same way as the snapshot tests so the two outputs can be compared.
   *
   * @param eob the EOB
   * @return the canonical JSON
   */
  private static String canonicalize(ExplanationOfBenefit eob) {
    var json = JsonSnapshotSerializer.toJson(eob);
    // the orderer renumbers by sequence, so an element without one can't be compared
    for (var field : List.of("diagnosis", "procedure", "careTeam", "supportingInfo", "item")) {
      for (var element : MAPPER.readTree(json).path(field)) {
        if (!element.has("sequence")) {
          throw new AssertionError(field + " element is missing its sequence: " + element);
        }
      }
    }
    return WRITER.writeValueAsString(EobSnapshotCanonicalizer.canonicalize(json));
  }
}
