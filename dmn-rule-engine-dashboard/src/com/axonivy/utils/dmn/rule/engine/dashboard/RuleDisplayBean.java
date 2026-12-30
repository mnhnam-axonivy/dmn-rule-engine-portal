package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

import com.axonivy.utils.dmn.rule.engine.version.VersionSource;
import com.axonivy.utils.dmn.rule.engine.version.VersionStatus;

import ch.ivyteam.ivy.environment.Ivy;

@Named
@RequestScoped
public class RuleDisplayBean {

  private static final String CMS = "/Dialogs/com/axonivy/utils/dmn/rule/engine/dashboard/";

  public String decisions(Rule rule) {
    return rule.decisions().stream().map(Rule.Decision::name).collect(Collectors.joining(", "));
  }

  /** Of the version in the editor. */
  public String state(RuleEditorController editor) {
    var version = editor.getVersion();
    return version == null ? "" : cms("VersionLabel", version.version()) + " · " + status(version.status());
  }

  public String status(VersionStatus status) {
    return cms("Status/" + status.name());
  }

  public String statusClass(VersionStatus status) {
    return switch (status) {
      case LIVE -> "font-medium text-green-600";
      case DRAFT -> "text-orange-600";
      case RETIRED -> "text-color-secondary";
    };
  }

  public String source(VersionSource source) {
    return cms("Source/" + source.name());
  }

  public String time(Instant time) {
    if (time == null) {
      return "";
    }
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(Ivy.session().getFormattingLocale())
        .withZone(ZoneId.systemDefault())
        .format(time);
  }

  private static String cms(String key, Object... params) {
    return Ivy.cms().co(CMS + key, List.of(params));
  }
}
