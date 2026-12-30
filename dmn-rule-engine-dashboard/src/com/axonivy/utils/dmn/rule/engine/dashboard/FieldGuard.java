package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.util.List;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

/** A version of a rule can go live if it keeps the fields that the processes map: those of the file of the project. */
final class FieldGuard {

  private final String model;
  private DmnModelInfo project;

  FieldGuard(String model) {
    this.model = model;
  }

  /** @return what keeps the version from going live, in words; empty if it can */
  List<String> changes(int version) {
    try {
      var client = RuleEngine.client();
      if (project == null) {
        project = client.describe(ApplicationDmnFiles.find(model).orElseThrow().content());
      }
      return FieldChanges.between(project, client.describe(VersionStore.current().content(model, version)));
    } catch (RuleEngineException ex) {
      return List.of(ex.getMessage());
    }
  }
}
