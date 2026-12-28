package gov.cms.bfd.server.ng.testUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.IntNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * This used to be fully recursive and could work for any resource, and the bones of that code are
 * still in here. Right now, this only works for an ExplanationOfBenefit represented by a Jackson
 * JsonNode.
 */
public class SnapshotDeterministicOrderer {

  // Component arrays that can be referenced by ExplanationOfBenefit.Item
  private static final Set<String> SEQUENCED_COMPONENTS =
      Set.of("diagnosis", "procedure", "careTeam", "supportingInfo");

  // Mapping of the ExplanationOfBenefit.Item.xSequence to the array in the EoB
  private static final Map<String, String> LINE_ITEM_MAP =
      Map.of(
          "diagnosisSequence", "diagnosis",
          "procedureSequence", "procedure",
          "careTeamSequence", "careTeam",
          "informationSequence", "supportingInfo");

  // These are component lists that we want to order, but do not contain a 'sequence' element and
  // can be ordered as is.
  private static final Set<String> UNSEQUENCED_COMPONENTS =
      Set.of("insurance", "adjudication", "extension", "total", "coding");

  private record SequencedComponent(ObjectNode component, Integer oldSequence) {}

  /**
   * State exists over the course of ordering and then is thrown away, wrapped in static function
   * call for convenience.
   *
   * @param eob the root JsonNode of a serialized ExplanationOfBenefit
   */
  public static void order(JsonNode eob) {
    if (eob.isObject()) {
      new SnapshotDeterministicOrderer().orderInternal((ObjectNode) eob);
    }
  }

  private void orderInternal(ObjectNode eob) {

    // Order unsequenced components
    orderArraysRecursively(eob);

    // EoB.Item contains important sequence references to 4 other component arrays, those are
    // handled together.
    orderItemArray(eob);
  }

  /**
   * Recursive array finder and reorderer for all unsequenced components.
   *
   * @param node the component, wherever in the chain
   */
  private static void orderArraysRecursively(JsonNode node) {
    if (node.isArray()) {
      node.forEach(SnapshotDeterministicOrderer::orderArraysRecursively);
    } else if (node.isObject()) {
      node.forEach(SnapshotDeterministicOrderer::orderArraysRecursively);
      for (var field : UNSEQUENCED_COMPONENTS) {
        var fieldNode = node.path(field);
        if (fieldNode.isArray()) {
          orderUnsequencedArray((ArrayNode) fieldNode);
        }
      }
    }
  }

  /**
   * Simple sorting of an ArrayNode based on the internal JsonNode's toString result.
   *
   * @param node the ArrayNode to be sorted
   */
  private static void orderUnsequencedArray(ArrayNode node) {
    var components = new ArrayList<JsonNode>();
    node.forEach(components::add);
    components.sort(Comparator.comparing(JsonNode::toString));
    node.removeAll();
    node.addAll(components);
  }

  /**
   * Orders each SEQUENCED_COMPONENTS array first, remember their old sequence, map to new sequence,
   * then populate item array with the new sequence numbers so that the numbers are all correct
   * still.
   *
   * @param eob the ObjectNode that represents the root of an Item array
   */
  private void orderItemArray(ObjectNode eob) {
    var sequenceMap = new HashMap<String, Map<Integer, Integer>>();

    // Remember old sequence
    for (var field : SEQUENCED_COMPONENTS) {
      var componentArrayNode = eob.path(field);
      if (componentArrayNode.isArray()) {
        sequenceMap.put(field, sortAndRenumber((ArrayNode) componentArrayNode));
      }
    }

    var itemNode = eob.path("item");
    if (itemNode.isArray()) {
      var itemArray = (ArrayNode) itemNode;

      for (var item : itemArray) {
        var itemComponent = (ObjectNode) item;

        for (var entry : LINE_ITEM_MAP.entrySet()) {
          var itemSequenceName = entry.getKey();
          var componentArrayName = entry.getValue();

          var remap = sequenceMap.get(componentArrayName);

          // This is always true for CareTeam and Procedure, and sometimes true for the other two.
          if (remap == null || !itemComponent.has(itemSequenceName)) {
            continue;
          }

          Consumer<JsonNode> updateItemComponent =
              node -> {
                var newSequence = remap.get(node.asInt());
                if (newSequence != null) {
                  itemComponent.set(itemSequenceName, IntNode.valueOf(newSequence));
                }
              };

          // Populate new sequence
          var itemSequence = itemComponent.get(itemSequenceName);
          if (itemSequence.isArray()) {
            itemSequence.asArray().forEach(updateItemComponent);
          } else {
            updateItemComponent.accept(itemSequence);
          }
        }
      }

      // With sequences fixed, we can order the ItemComponent array
      sortAndRenumber(itemArray);
    }
  }

  /**
   * Sorts elements by toString after removing sequence, then renumbers them and re-adds the
   * sequence element.
   *
   * @param node an ArrayNode to be sorted (after removing the sequence element)
   * @return the old and new positions of the sequences (for tracking the ItemComponent sequence of
   *     children arrays)
   */
  private static Map<Integer, Integer> sortAndRenumber(ArrayNode node) {
    var elements = removeAndRecordSequence(node);
    elements.sort(Comparator.comparing(e -> e.component().toString()));

    var remap = new HashMap<Integer, Integer>();
    node.removeAll();
    for (int i = 0; i < elements.size(); i++) {
      var element = elements.get(i);
      remap.put(element.oldSequence(), i + 1);
      // Re-add sequence
      element.component().set("sequence", IntNode.valueOf(i + 1));
      node.add(element.component());
    }
    return remap;
  }

  /**
   * Strips the sequence element, creates a tuple of the element and the old sequence.
   *
   * @param node the array we're stripping and recording.
   * @return a list of Tuple(component, sequence).
   */
  private static List<SequencedComponent> removeAndRecordSequence(ArrayNode node) {
    var elements = new ArrayList<SequencedComponent>();
    node.forEach(
        e -> {
          var component = (ObjectNode) e;
          var oldSequence = component.get("sequence").asInt();
          component.remove("sequence");
          elements.add(new SequencedComponent(component, oldSequence));
        });
    return elements;
  }
}
