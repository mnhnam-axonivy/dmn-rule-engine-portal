package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.CollectionCondition.exactTexts;
import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;

@IvyWebTest(browser = "chrome")
class RuleDashboardWebIT {

  private RuleDashboardPage dashboard;

  @BeforeEach
  void openDashboard(WebAppFixture fixture) {
    fixture.login("ruleadmin", "ruleadmin");
    dashboard = RuleDashboardPage.open();
  }

  @Test
  void rules_areSortedFilteredAndRefreshed() {
    dashboard.rule("invoice-discount").shouldHave(text("Project dmn-rule-engine-demo"), text("invoice_discount"));

    dashboard.sortByName();
    dashboard.ruleNames().shouldHave(exactTexts("invoice-discount", "invoice-discount-unique", "unreadable"));
    dashboard.sortByName();
    dashboard.ruleNames().shouldHave(exactTexts("unreadable", "invoice-discount-unique", "invoice-discount"));

    dashboard.filterByName("unique");
    dashboard.ruleNames().shouldHave(exactTexts("invoice-discount-unique"));
    dashboard.refresh();
    dashboard.ruleNames().shouldHave(exactTexts("invoice-discount-unique"));
  }

  @Test
  void clickOnARule_showsWhatItDecides() {
    dashboard.showDetails("invoice-discount").shouldHave(text("Project dmn-rule-engine-demo"));

    dashboard.decisions().shouldHave(size(1));
    dashboard.decisions().first().shouldHave(text("invoice_discount"), text("invoice tInvoice"), text("tInvoiceDiscount"));
  }

  @Test
  void fileTheDmnEngineCannotRead_isMarkedWithTheReason() {
    var unreadable = dashboard.rule("unreadable");

    unreadable.$(".pi-exclamation-triangle").should(exist);
    unreadable.shouldHave(text("_input_missing"));
  }
}
