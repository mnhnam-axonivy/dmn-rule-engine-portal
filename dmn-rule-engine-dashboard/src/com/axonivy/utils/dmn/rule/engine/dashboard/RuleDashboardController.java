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
import com.axonivy.utils.dmn.rule.engine.version.RuleVersion;
import com.axonivy.utils.dmn.rule.engine.version.VersionStatus;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

import ch.ivyteam.ivy.environment.Ivy;

public class RuleDashboardController implements Serializable {

  private static final long serialVersionUID = 1L;
  private static final String CMS = "/Dialogs/com/axonivy/utils/dmn/rule/engine/dashboard/RuleDashboard/Messages/";

  private List<Rule> rules = List.of();
  private List<Rule> filteredRules;
  private Rule selected;
  private List<VersionRow> versions = List.of();
  private final List<Notice> notices = new ArrayList<>();
  private String problem;

  public RuleDashboardController() {
    load();
  }

  public void load() {
    try {
      var client = RuleEngine.client();
      var store = VersionStore.current();
      // not immutable: PrimeFaces sorts the list of its table in place
      rules = new ArrayList<>(ApplicationDmnFiles.list().stream().map(file -> rule(client, store, file)).toList());
      problem = null;
    } catch (RuleEngineException ex) {
      rules = List.of();
      problem = ex.getMessage();
    }
  }

  public void showDetails() {
    notices.clear();
    loadVersions();
  }

  /** A version that changes the fields of the rule stays as it is. */
  public void activate(RuleVersion version) {
    notices.clear();
    var model = selected.name();
    try {
      var changes = new FieldGuard(model).changes(version.version());
      if (changes.isEmpty()) {
        VersionStore.current().activate(model, version.version(), Ivy.session().getSessionUserName());
        notices.add(Notice.info(cms("Activated", model, version.version())));
      } else {
        notices.add(Notice.error(cms("NotActivated", model, version.version())));
        changes.forEach(change -> notices.add(Notice.error(change)));
      }
    } catch (RuleEngineException ex) {
      notices.add(Notice.error(ex.getMessage()));
    }
    load();
    rules.stream().filter(rule -> rule.name().equals(model)).findFirst().ifPresent(this::setSelected);
    loadVersions();
  }

  /** Of the selected rule, each with what keeps it from going live. */
  private void loadVersions() {
    var guard = new FieldGuard(selected.name());
    versions = VersionStore.current().versions(selected.name()).stream()
        .map(version -> new VersionRow(version,
            version.status() == VersionStatus.LIVE ? List.of() : guard.changes(version.version())))
        .toList();
  }

  private static Rule rule(RuleEngineClient client, VersionStore store, DmnFile file) {
    store.syncProjectFile(file.model(), file.content());
    var versions = store.versions(file.model());
    var live = versions.stream()
        .filter(version -> version.status() == VersionStatus.LIVE)
        .findFirst()
        .orElseThrow()
        .version();
    try {
      var decisions = decisions(client.describe(file.content()));
      return new Rule(file.model(), file.project(), decisions, null, versions.size(), live);
    } catch (RuleEngineException ex) {
      if (ex.code() != ErrorCode.INVALID_MODEL) {
        throw ex;
      }
      return new Rule(file.model(), file.project(), List.of(), ex.getMessage(), versions.size(), live);
    }
  }

  private static String cms(String key, Object... params) {
    return Ivy.cms().co(CMS + key, List.of(params));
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

  /** Of the selected rule, the newest first. */
  public List<VersionRow> getVersions() {
    return versions;
  }

  /** What the last action on a version did. */
  public List<Notice> getNotices() {
    return notices;
  }

  /** @return why the rules cannot be listed, else null */
  public String getProblem() {
    return problem;
  }
}
