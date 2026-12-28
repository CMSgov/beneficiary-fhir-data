package gov.cms.bfd.server.ng.testUtil;

import com.deblock.jsondiff.diff.JsonDiff;
import com.deblock.jsondiff.viewer.OnlyErrorDiffViewer;
import com.deblock.jsondiff.viewer.PatchDiffViewer;

/** Formats a JSON diff into a GitHub style patch. */
public class JsonDiffFormatter {

  /**
   * Formatted diff. Tuples are my friend.
   *
   * @param patch the patch file
   * @param message assertions
   */
  public record FormattedDiff(String patch, String message) {}

  /**
   * Formats the diff.
   *
   * @param jsondiff the diff
   * @return the formatted diff
   */
  public static FormattedDiff format(JsonDiff jsondiff) {
    // Adds a helpful bit of text at the end that spits out the specific JSON paths that have diffs
    final var errorsView = OnlyErrorDiffViewer.from(jsondiff).toString();
    final var diff = PatchDiffViewer.from(jsondiff);
    var diffStr = diff.toString();

    // Generates a GitHub style diff with a few extra lines below and above the diff marker to add
    // context
    final var extraLines = 5;
    // Length of the header in the patch file
    final var headerLength = 2;
    final var newline = "\n";
    final var diffMarkerAdd = "+";
    final var diffMarkerSubtract = "-";
    final var diffLines = diffStr.split(newline);

    var linesInOldFile = 0;
    var linesInNewFile = 0;
    var result = new StringBuilder(newline);
    for (var i = 0; i < diffLines.length; i++) {
      if (i >= headerLength) {
        if (!diffLines[i].startsWith(diffMarkerAdd)) {
          linesInOldFile++;
        }
        if (!diffLines[i].startsWith(diffMarkerSubtract)) {
          linesInNewFile++;
        }
      }

      for (var j = Math.max(0, i - extraLines);
          j < Math.min(diffLines.length, i + extraLines);
          j++) {
        if (diffLines[j].startsWith(diffMarkerSubtract) || diffLines[j].startsWith(diffMarkerAdd)) {
          result.append(diffLines[i]).append(newline);
          break;
        }
      }
    }
    // Replace the default header of "@@ @@" because it doesn't render in Intellij without the line
    // numbers included.
    // The patch always starts at line 0 so we can hardcode this part in the header.
    diffStr =
        diffStr.replace(
            "@@ @@", String.format("@@ -0,%d +0,%d @@", linesInOldFile, linesInNewFile));
    return new FormattedDiff(diffStr, result + newline + errorsView);
  }
}
