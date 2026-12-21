package gov.cms.bfd.server.ng.testUtil;

import java.util.TreeMap;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Creates a JsonNode factory that uses a {@link TreeMap} instead of the default {@link
 * java.util.LinkedHashMap}. This forces the JSON document to serialize its nodes in alphabetical
 * order rather than insertion order.
 */
public class SortingNodeFactory extends JsonNodeFactory {
  @Override
  public ObjectNode objectNode() {
    return new ObjectNode(this, new TreeMap<>());
  }
}
