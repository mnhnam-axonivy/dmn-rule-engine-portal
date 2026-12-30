package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.CollectionCondition.exactTexts;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.InvoicePricingPage;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleEditorPage;

@IvyWebTest(browser = "chrome")
class RuleRollbackWebIT {

  private static final String RULE = "invoice-discount";

  private RuleDashboardPage dashboard;

  @BeforeEach
  void openDashboard(WebAppFixture fixture) {
    fixture.login("ruleadmin", "ruleadmin");
    StoredVersions.delete();
    RuleEditorPage.keepEditor();
    dashboard = RuleDashboardPage.open();
  }

  @Test
  void rollBack_makesTheVersionLiveThatWasLiveBefore_forTheProcesses() {
    var editor = dashboard.edit(RULE);
    editor.change("&quot;Silver customer&quot;", "&quot;Silver customer of the Portal&quot;");
    editor.saveAndActivate();
    editor.state().shouldHave(text("Version 2"), text("Live"));
    InvoicePricingPage.discountReason().shouldHave(exactText("Silver customer of the Portal"));

    dashboard = RuleDashboardPage.open();
    dashboard.showDetails(RULE);
    dashboard.rollBack();

    dashboard.notices().shouldHave(exactTexts(
        "Version 1 of invoice-discount is live again. The processes use it from their next evaluation."));
    dashboard.version(2).shouldHave(text("Retired"), text("rolled back by ruleadmin"));
    dashboard.version(1).shouldHave(text("Live"));
    InvoicePricingPage.discountReason().shouldHave(exactText("Silver customer"));
  }

  @Test
  void rollBack_saysIfNoVersionWasLiveBefore() {
    dashboard.showDetails(RULE);

    dashboard.rollBack();

    dashboard.notices().shouldHave(exactTexts("No version of invoice-discount was live before version 1."));
  }
}
