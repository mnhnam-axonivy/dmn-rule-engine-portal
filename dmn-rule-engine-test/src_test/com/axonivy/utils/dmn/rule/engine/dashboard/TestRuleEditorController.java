package com.axonivy.utils.dmn.rule.engine.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestRuleEditorController {

  @Test
  void open_showsTheFileOfTheProject() {
    var editor = RuleEditorController.open("discount");

    assertThat(editor.getModel()).isEqualTo("discount");
    assertThat(editor.getDmn()).contains("<definitions").contains("name=\"discount\"");
    assertThat(editor.getProblem()).isNull();
  }

  @Test
  void open_saysWhy_ifNoProjectHasTheRule() {
    var editor = RuleEditorController.open("no-such-rule");

    assertThat(editor.getDmn()).isNull();
    assertThat(editor.getProblem()).isEqualTo("No project of this application has a rule no-such-rule.");
  }
}
