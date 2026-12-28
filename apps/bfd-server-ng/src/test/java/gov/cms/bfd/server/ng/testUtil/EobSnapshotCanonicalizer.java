package gov.cms.bfd.server.ng.testUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.DecimalNode;
import tools.jackson.databind.node.ObjectNode;

/** Helper class for reporter and comparator to use the deterministic orderer, wraps that logic. */
public final class EobSnapshotCanonicalizer {

  private static final JsonMapper KEY_ORDERING_MAPPER =
      JsonMapper.builder().nodeFactory(new SortingNodeFactory()).build();

  private EobSnapshotCanonicalizer() {}

  /**
   * Searches and orders EoBs in a JSON string.
   *
   * @param rawJson the JSON string from a result or snapshot
   * @return a JsonNode with all the EoB's reordered
   */
  public static JsonNode canonicalize(String rawJson) {
    var node = KEY_ORDERING_MAPPER.readTree(rawJson);
    searchAndCanonicalizeEobRecursive(node);
    return node;
  }

  /**
   * Sometimes EoB's are in bundles or entries, need to just search the node recursively for all
   * EoB's. This is good because it means it's easier to make it resource agnostic in the future.
   * Same recursive logic as the orderer.
   *
   * @param node the root node of whatever test output and snapshot input we have
   */
  private static void searchAndCanonicalizeEobRecursive(JsonNode node) {
    if (node.isArray()) {
      node.forEach(EobSnapshotCanonicalizer::searchAndCanonicalizeEobRecursive);
    } else if (node.isObject()) {
      // We've found an EoB, order the elements in it. Numbers are normalized first since the
      // orderer sorts arrays by their contents.
      if (node.path("resourceType").asString("").equals("ExplanationOfBenefit")) {
        normalizeNumbers(node);
        SnapshotDeterministicOrderer.order(node);
      } else {
        node.forEach(EobSnapshotCanonicalizer::searchAndCanonicalizeEobRecursive);
      }
    }
  }

  /**
   * Writes every number without trailing zeros. The same value can be written with different
   * precision (1169.0 vs 1169) depending on where it came from.
   *
   * @param node the node to update in place
   */
  private static void normalizeNumbers(JsonNode node) {
    if (node instanceof ObjectNode object) {
      for (var name : new ArrayList<>(object.propertyNames())) {
        var value = object.get(name);
        if (value.isNumber()) {
          object.set(name, stripTrailingZeros(value));
        }
      }
    } else if (node instanceof ArrayNode array) {
      for (var i = 0; i < array.size(); i++) {
        if (array.get(i).isNumber()) {
          array.set(i, stripTrailingZeros(array.get(i)));
        }
      }
    }
    node.forEach(EobSnapshotCanonicalizer::normalizeNumbers);
  }

  private static JsonNode stripTrailingZeros(JsonNode number) {
    return DecimalNode.valueOf(
        new BigDecimal(number.decimalValue().stripTrailingZeros().toPlainString()));
  }
}
