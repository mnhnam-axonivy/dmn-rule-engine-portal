package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;
import java.util.List;

import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;

import ch.ivyteam.ivy.environment.Ivy;

/** The DMN editor of Apache KIE runs in the browser (rule-editor.js) and shows the DMN it gets from here. */
public class RuleEditorController implements Serializable {

  private static final long serialVersionUID = 1L;
  private static final String CMS = "/Dialogs/com/axonivy/utils/dmn/rule/engine/dashboard/RuleEditor/Messages/";

  private final String model;
  private String dmn;
  private String problem;

  private RuleEditorController(String model) {
    this.model = model;
  }

  public static RuleEditorController open(String model) {
    var editor = new RuleEditorController(model);
    try {
      editor.dmn = ApplicationDmnFiles.find(model)
          .orElseThrow(() -> new RuleEngineException(Ivy.cms().co(CMS + "NoModel", List.of(String.valueOf(model)))))
          .content();
    } catch (RuleEngineException ex) {
      editor.problem = ex.getMessage();
    }
    return editor;
  }

  public String getModel() {
    return model;
  }

  public String getDmn() {
    return dmn;
  }

  /** @return why the rule cannot be shown, else null */
  public String getProblem() {
    return problem;
  }
}
