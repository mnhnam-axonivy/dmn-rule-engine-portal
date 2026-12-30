package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.utils.DmnMessageUtils;
import com.axonivy.utils.dmn.rule.engine.version.RuleVersion;
import com.axonivy.utils.dmn.rule.engine.version.VersionStatus;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

import ch.ivyteam.ivy.environment.Ivy;

/** The DMN editor of Apache KIE runs in the browser (rule-editor.js) and hands the DMN over before a check or a save. */
public class RuleEditorController implements Serializable {

  private static final long serialVersionUID = 1L;
  private static final String CMS = "/Dialogs/com/axonivy/utils/dmn/rule/engine/dashboard/RuleEditor/Messages/";
  private static final int MAX_FINDINGS = 12;

  private final String model;
  private final boolean readOnly;
  private RuleVersion version;
  private String dmn;
  private String description;
  private boolean saved;
  private final List<Notice> notices = new ArrayList<>();

  private RuleEditorController(String model, boolean readOnly) {
    this.model = model;
    this.readOnly = readOnly;
  }

  /** @param version null or 0 for the live version */
  public static RuleEditorController open(String model, Integer version, Boolean readOnly) {
    var editor = new RuleEditorController(model, !Boolean.FALSE.equals(readOnly));
    try {
      editor.read(version == null ? 0 : version);
    } catch (RuleEngineException ex) {
      editor.notices.add(Notice.error(ex.getMessage()));
    }
    return editor;
  }

  private void read(int asked) {
    var file = ApplicationDmnFiles.find(model)
        .orElseThrow(() -> new RuleEngineException(cms("NoModel", String.valueOf(model))));
    var store = VersionStore.current();
    store.syncProjectFile(model, file.content());
    version = store.versions(model).stream()
        .filter(each -> asked > 0 ? each.version() == asked : each.status() == VersionStatus.LIVE)
        .findFirst()
        .orElseThrow(() -> new RuleEngineException(cms("NoVersion", model, asked)));
    dmn = store.content(model, version.version());
  }

  public void check() {
    start();
    try {
      var messages = RuleEngine.client().validate(dmn);
      var hasErrors = DmnMessageUtils.hasErrors(messages);
      notices.add(hasErrors ? Notice.error(cms("Invalid", model)) : Notice.info(cms("Valid", model)));
      findings(messages);
    } catch (RuleEngineException ex) {
      notices.add(Notice.error(ex.getMessage()));
    }
  }

  /**
   * A rule with errors is not stored, and neither is one that a version has already.
   *
   * @param activate whether the version goes live too; one that changes the fields of the rule stays a draft
   */
  public void save(boolean activate) {
    start();
    try {
      var messages = RuleEngine.client().validate(dmn);
      if (DmnMessageUtils.hasErrors(messages)) {
        notices.add(Notice.error(cms("Invalid", model)));
        findings(messages);
        return;
      }
      var store = VersionStore.current();
      var unchanged = store.find(model, dmn);
      version = unchanged
          .orElseGet(() -> store.save(model, dmn, Ivy.session().getSessionUserName(), StringUtils.trimToNull(description)));
      description = null;
      saved = true;
      if (activate) {
        activate(store);
      } else {
        notices.add(Notice.info(cms(unchanged.isPresent() ? "NoChange" : "SavedDraft", model, version.version())));
      }
    } catch (RuleEngineException ex) {
      notices.add(Notice.error(ex.getMessage()));
    }
  }

  private void activate(VersionStore store) {
    var changes = new FieldGuard(model).changes(version.version());
    if (changes.isEmpty()) {
      version = store.activate(model, version.version(), Ivy.session().getSessionUserName());
      notices.add(Notice.info(cms("SavedLive", model, version.version())));
    } else {
      notices.add(Notice.warn(cms("KeptAsDraft", model, version.version())));
      changes.forEach(change -> notices.add(Notice.warn(change)));
    }
  }

  private void start() {
    notices.clear();
    saved = false;
  }

  private void findings(List<DmnMessage> messages) {
    messages.stream().limit(MAX_FINDINGS).forEach(message -> notices.add(finding(message)));
    if (messages.size() > MAX_FINDINGS) {
      notices.add(Notice.warn(cms("MoreFindings", messages.size() - MAX_FINDINGS)));
    }
  }

  private static Notice finding(DmnMessage message) {
    var source = StringUtils.isBlank(message.sourceId()) ? "" : " (" + message.sourceId() + ")";
    var text = message.message() + source;
    return message.isError() ? Notice.error(text) : Notice.warn(text);
  }

  private static String cms(String key, Object... params) {
    return Ivy.cms().co(CMS + key, List.of(params));
  }

  public String getModel() {
    return model;
  }

  public boolean isReadOnly() {
    return readOnly;
  }

  /** @return the version in the editor; null if the rule cannot be shown */
  public RuleVersion getVersion() {
    return version;
  }

  public String getDmn() {
    return dmn;
  }

  public void setDmn(String dmn) {
    this.dmn = dmn;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  /** @return whether the last save left the DMN of the editor stored as a version */
  public boolean isSaved() {
    return saved;
  }

  public List<Notice> getNotices() {
    return notices;
  }
}
