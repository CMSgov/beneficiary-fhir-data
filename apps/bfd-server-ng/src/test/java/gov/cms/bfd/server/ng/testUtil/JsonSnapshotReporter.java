package gov.cms.bfd.server.ng.testUtil;

import au.com.origin.snapshots.Snapshot;
import au.com.origin.snapshots.reporters.SnapshotReporter;
import com.deblock.jsondiff.DiffGenerator;
import com.deblock.jsondiff.matcher.CompositeJsonMatcher;
import com.deblock.jsondiff.matcher.StrictJsonArrayPartialMatcher;
import com.deblock.jsondiff.matcher.StrictJsonObjectPartialMatcher;
import com.deblock.jsondiff.matcher.StrictPrimitivePartialMatcher;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import lombok.SneakyThrows;
import org.apache.commons.io.FileUtils;
import org.opentest4j.AssertionFailedError;

/**
 * Snapshot reporter implementation, handles pretty printing and comparing differently ordered
 * snapshots.
 */
public class JsonSnapshotReporter implements SnapshotReporter {

  @Override
  public boolean supportsFormat(String outputFormat) {
    return outputFormat.equals("json") || outputFormat.equals("fhir+json");
  }

  @SneakyThrows
  @Override
  public void report(Snapshot previous, Snapshot current) {
    if (previous.getBody().isEmpty()) {
      return;
    }

    // We need to canonicalize the both the snapshot and the test output so that the diff is
    // meaningful and not randomly
    // mismatched or unordered issues.
    var keyOrderingObjectMapper =
        JsonMapper.builder().nodeFactory(new SortingNodeFactory()).build();

    final var previousCanonical =
        keyOrderingObjectMapper
            .writerWithDefaultPrettyPrinter()
            .writeValueAsString(EobSnapshotCanonicalizer.canonicalize(previous.getBody()));
    final var currentCanonical =
        keyOrderingObjectMapper
            .writerWithDefaultPrettyPrinter()
            .writeValueAsString(EobSnapshotCanonicalizer.canonicalize(current.getBody()));

    final var jsonMatcher =
        new CompositeJsonMatcher(
            new StrictJsonArrayPartialMatcher(),
            new StrictJsonObjectPartialMatcher(),
            new StrictPrimitivePartialMatcher());

    final var jsondiff = DiffGenerator.diff(previousCanonical, currentCanonical, jsonMatcher);
    final var formattedDiff = JsonDiffFormatter.format(jsondiff);

    // Save the diff to a patch file, so it can be viewed using a diff tool if desired

    FileUtils.writeStringToFile(
        SnapshotHelper.getPatchfile(getClass(), current.getName()),
        formattedDiff.patch(),
        StandardCharsets.UTF_8);
    throw new AssertionFailedError(formattedDiff.message());
  }
}
