package com.axonivy.utils.dmn.rule.engine.evaluation;

import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.core.DmnResult;
import com.axonivy.utils.dmn.rule.engine.core.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.core.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.project.DmnFile;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

public final class Evaluator {

  private interface Errors {
    String MODEL_NOT_FOUND = "The project has no model '%s'.";
    String EVALUATION_FAILED = "Decision '%s' of model '%s' failed: %s";
  }

  private Evaluator() {}

  public static EvaluateResponse evaluate(RuleEngineClient client, DmnFileLoader loader, String model,
      String decision, Map<String, Object> input) {
    return evaluate(client, file(loader, model), decision, input);
  }

  /** The file of the project, with the DMN of the live version if a user activated one. */
  public static DmnFile file(DmnFileLoader loader, String model) {
    var file = loader.find(model)
        .orElseThrow(() -> refused(ErrorCode.MODEL_NOT_FOUND, Errors.MODEL_NOT_FOUND.formatted(model)));
    var store = VersionStore.current();
    return store.live(model)
        .filter(live -> live.activatedBy() != null)
        .map(live -> new DmnFile(model, file.project(), store.content(model, live.version())))
        .orElse(file);
  }

  public static EvaluateResponse evaluate(RuleEngineClient client, DmnFile file, String decision,
      Map<String, Object> input) {
    var result = client.evaluate(file.content(), decision, input);
    var evaluated = result.decisions().get(decision);
    if (!evaluated.succeeded()) {
      var error = Errors.EVALUATION_FAILED.formatted(decision, file.model(), error(result, evaluated));
      throw refused(ErrorCode.EVALUATION_FAILED, error);
    }
    return new EvaluateResponse(evaluated.result(), result.messages());
  }

  /** The decision itself only says that it failed; the cause is in the messages of the result. */
  private static String error(DmnResult result, DmnResult.Decision decision) {
    return result.messages().stream()
        .filter(DmnMessage::isError)
        .map(DmnMessage::message)
        .findFirst()
        .orElse(decision.status());
  }

  private static RuleEngineException refused(ErrorCode code, String message) {
    return new RuleEngineException(code, message, null);
  }
}
