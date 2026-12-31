package com.axonivy.utils.dmn.rule.engine.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ch.ivyteam.ivy.application.app.Application;
import ch.ivyteam.ivy.environment.IvyTest;
import ch.ivyteam.ivy.security.exec.Sudo;
import ch.ivyteam.ivy.workflow.IWorkflowProcessModelVersion;
import ch.ivyteam.ivy.workflow.start.IWebStartable;

@IvyTest
class TestRuleDashboardStart {

  /** The Portal shows its tab of the rules if it finds a start whose id ends with this path. */
  private static final String PATH_THE_PORTAL_LOOKS_FOR = "dmn-rule-engine-dashboard/RuleDashboard/dashboard.ivp";

  @Test
  void dashboard_isFoundByThePathThePortalLooksFor() {
    var starts = Sudo.get(() -> Application.current().projects().all()
        .flatMap(project -> IWorkflowProcessModelVersion.of(project).getAllStartables())
        .map(IWebStartable::getId)
        .toList());

    assertThat(starts).anySatisfy(start -> assertThat(start).endsWith(PATH_THE_PORTAL_LOOKS_FOR));
  }
}
