package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.core.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.dashboard.Rule.Decision;
import com.axonivy.utils.dmn.rule.engine.dashboard.Rule.Field;
import com.axonivy.utils.dmn.rule.engine.project.DmnFile;

public class RuleDashboardController implements Serializable {

  private static final long serialVersionUID = 1L;

  private List<Rule> rules = List.of();
  private List<Rule> filteredRules;
  private Rule selected;
  private String problem;

  public RuleDashboardController() {
    load();
  }

  public void load() {
    try {
      var client = RuleEngine.client();
      // not immutable: PrimeFaces sorts the list of its table in place
      rules = new ArrayList<>(ApplicationDmnFiles.list().stream().map(file -> rule(client, file)).toList());
      problem = null;
    } catch (RuleEngineException ex) {
      rules = List.of();
      problem = ex.getMessage();
    }
  }

  private static Rule rule(RuleEngineClient client, DmnFile file) {
    try {
      return new Rule(file.model(), file.project(), decisions(client.describe(file.content())), null);
    } catch (RuleEngineException ex) {
      if (ex.code() != ErrorCode.INVALID_MODEL) {
        throw ex;
      }
      return new Rule(file.model(), file.project(), List.of(), ex.getMessage());
    }
  }

  private static List<Decision> decisions(DmnModelInfo info) {
    return info.decisions().entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .map(decision -> new Decision(decision.getKey(), fields(decision.getValue()), decision.getValue().type().name()))
        .toList();
  }

  private static List<Field> fields(DmnModelInfo.Decision decision) {
    return decision.inputs().entrySet().stream()
        .map(input -> new Field(input.getKey(), input.getValue().name()))
        .toList();
  }

  public List<Rule> getRules() {
    return rules;
  }

  public List<Rule> getFilteredRules() {
    return filteredRules;
  }

  public void setFilteredRules(List<Rule> filteredRules) {
    this.filteredRules = filteredRules;
  }

  public Rule getSelected() {
    return selected;
  }

  public void setSelected(Rule selected) {
    this.selected = selected;
  }

  /** @return why the rules cannot be listed, else null */
  public String getProblem() {
    return problem;
  }
}
