package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;

@IvyWebTest(browser = "chrome")
class RuleEditorWebIT {

  private static final String RULE = "invoice-discount";

  private RuleDashboardPage dashboard;

  @BeforeEach
  void openDashboard(WebAppFixture fixture) {
    fixture.login("ruleadmin", "ruleadmin");
    dashboard = RuleDashboardPage.open();
  }

  @Test
  void view_showsTheRuleReadOnly_andCloseShowsTheListAgain() {
    var editor = dashboard.view(RULE);

    editor.bar().shouldHave(text(RULE), text("Read-only"));
    editor.shouldShowNode("invoice_discount");
    editor.shouldHavePalette(false);

    editor.close();
    dashboard.rule(RULE).shouldBe(visible);
  }
}
