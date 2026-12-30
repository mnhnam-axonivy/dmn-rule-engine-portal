package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo.Decision;

/**
 * What a version changes in the fields that the processes map: the decisions, the inputs each one needs and the type
 * of its result, and a new input of the model that no decision needs. The rows of a decision table are no fields.
 */
public final class FieldChanges {

  private interface Changes {
    String DECISION_ADDED = "the decision '%s' is new";
    String DECISION_REMOVED = "the decision '%s' is gone";
    String INPUT_ADDED = "the decision '%s' has the new input '%s'";
    String INPUT_REMOVED = "the decision '%s' no longer has the input '%s'";
    String INPUT_RETYPED = "the input '%2$s' of the decision '%1$s' changes from %3$s to %4$s";
    String RESULT_RETYPED = "the result of the decision '%s' changes from %s to %s";
    String MODEL_INPUT_ADDED = "the model has the new input '%s', which no decision needs";
  }

  private FieldChanges() {}

  /** @return the changes from the file of the project to the version, in words and by name; empty if there are none */
  public static List<String> between(DmnModelInfo project, DmnModelInfo version) {
    var changes = new ArrayList<String>();
    project.decisions().keySet().stream()
        .filter(name -> !version.decisions().containsKey(name))
        .sorted()
        .forEach(name -> changes.add(Changes.DECISION_REMOVED.formatted(name)));
    new TreeMap<>(version.decisions()).forEach((name, decision) -> {
      var before = project.decisions().get(name);
      if (before == null) {
        changes.add(Changes.DECISION_ADDED.formatted(name));
      } else {
        compare(changes, name, before, decision);
      }
    });
    var needed = version.decisions().values().stream()
        .flatMap(decision -> decision.inputs().keySet().stream())
        .collect(Collectors.toSet());
    version.inputs().keySet().stream()
        .filter(input -> !needed.contains(input) && !project.inputs().containsKey(input))
        .sorted()
        .forEach(input -> changes.add(Changes.MODEL_INPUT_ADDED.formatted(input)));
    return changes;
  }

  private static void compare(List<String> changes, String name, Decision before, Decision after) {
    new TreeMap<>(before.inputs()).forEach((input, type) -> {
      var changed = after.inputs().get(input);
      if (changed == null) {
        changes.add(Changes.INPUT_REMOVED.formatted(name, input));
      } else if (!type.equals(changed)) {
        changes.add(Changes.INPUT_RETYPED.formatted(name, input, type.name(), changed.name()));
      }
    });
    after.inputs().keySet().stream()
        .filter(input -> !before.inputs().containsKey(input))
        .sorted()
        .forEach(input -> changes.add(Changes.INPUT_ADDED.formatted(name, input)));
    if (!before.type().equals(after.type())) {
      changes.add(Changes.RESULT_RETYPED.formatted(name, before.type().name(), after.type().name()));
    }
  }
}
