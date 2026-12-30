package com.axonivy.utils.dmn.rule.engine.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;
import com.axonivy.utils.dmn.rule.engine.version.StoredVersions;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

import ch.ivyteam.ivy.environment.IvyTest;
import ch.ivyteam.ivy.project.model.basic.BasicProject;

@IvyTest
class TestEvaluator {

  @TempDir
  private Path directory;

  @ParameterizedTest
  @MethodSource("answers")
  void evaluate_answersOnlyTheAskedDecision(String model, String decision, int a, Integer result,
      List<String> messages) throws IOException {
    try (var loader = loader()) {
      var response = Evaluator.evaluate(RuleEngine.client(), loader, model, decision, Map.of("a", a));

      assertThat(response.result()).isEqualTo(result);
      assertThat(response.messages()).extracting(DmnMessage::message)
          .zipSatisfy(messages, (message, start) -> assertThat(message).startsWith(start));
    }
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> answers() {
    return Stream.of(
        argumentSet("without evaluating another decision", "numbers", "doubled", 2, 4, List.of()),
        argumentSet("with its warnings", "table", "size", 0, null, List.of("No rule matched")));
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void evaluate_refusesWithAReadableMessage(String model, String decision, ErrorCode code, String message)
      throws IOException {
    try (var loader = loader()) {
      assertThatThrownBy(() -> Evaluator.evaluate(RuleEngine.client(), loader, model, decision, Map.of("a", 3)))
          .hasMessageStartingWith(message)
          .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> refusals() {
    return Stream.of(
        argumentSet("an unknown model", "missing", "doubled", ErrorCode.MODEL_NOT_FOUND,
            "The project has no model 'missing'."),
        argumentSet("no model", null, "doubled", ErrorCode.MODEL_NOT_FOUND, "The project has no model 'null'."),
        argumentSet("an unknown decision", "numbers", "bonus", ErrorCode.DECISION_NOT_FOUND,
            "The model has no decision 'bonus'. Its decisions are: doubled, tripled"),
        argumentSet("a decision that fails", "table", "size", ErrorCode.EVALUATION_FAILED,
            "Decision 'size' of model 'table' failed: UNIQUE hit policy decision tables can only have one"));
  }

  @Test
  void evaluate_usesTheLiveVersion_ifAUserActivatedItOrRolledBackToIt() throws IOException {
    var store = VersionStore.current();
    try (var loader = loader()) {
      store.syncProjectFile("numbers", DmnModels.TWO_DECISIONS.replace("a * 2", "a * 3"));
      assertThat(doubled(loader)).as("the file of the project decides, also one that is newer than its version")
          .isEqualTo(4);

      var draft = store.save("numbers", DmnModels.TWO_DECISIONS.replace("a * 2", "a * 5"), "ann", null);
      assertThat(doubled(loader)).as("a draft does not decide").isEqualTo(4);

      store.activate("numbers", draft.version(), "ann");
      assertThat(doubled(loader)).isEqualTo(10);

      store.rollback("numbers", "ann");
      assertThat(doubled(loader)).as("the version that was live before, not the file of today").isEqualTo(6);
    } finally {
      StoredVersions.delete();
    }
  }

  private static Object doubled(DmnFileLoader loader) {
    return Evaluator.evaluate(RuleEngine.client(), loader, "numbers", "doubled", Map.of("a", 2)).result();
  }

  private DmnFileLoader loader() throws IOException {
    var root = directory.resolve("shop");
    Files.createDirectories(root.resolve("dmn"));
    Files.writeString(root.resolve("dmn/numbers.dmn"), DmnModels.TWO_DECISIONS);
    Files.writeString(root.resolve("dmn/table.dmn"), DmnModels.OVERLAPPING_RULES);
    return new DmnFileLoader(BasicProject.create().id("shop").name("shop").path(root).required(List.of()).build());
  }
}
