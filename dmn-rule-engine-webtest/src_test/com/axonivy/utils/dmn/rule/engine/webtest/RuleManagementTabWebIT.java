package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.open;
import static com.codeborne.selenide.Selenide.switchTo;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.EngineUrl;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;
import com.codeborne.selenide.ElementsCollection;

/** The tab Rule Management in the Admin Settings of Portal. */
@IvyWebTest(browser = "chrome")
class RuleManagementTabWebIT {

  private static final String TAB = "Rule Management";

  @Test
  void adminSettings_showTheDashboard_toARuleAdministrator(WebAppFixture fixture) {
    fixture.login("ruleadmin", "ruleadmin");

    adminSettingsTabs().findBy(text(TAB)).click();

    switchTo().frame($("#rule-dashboard-frame").shouldBe(visible));
    new RuleDashboardPage().rule("invoice-discount").shouldBe(visible);
  }

  @Test
  void adminSettings_haveNoTab_forAnAdministratorWithoutTheRole(WebAppFixture fixture) {
    fixture.login("admin", "admin");

    adminSettingsTabs().findBy(text(TAB)).shouldNot(exist);
  }

  private static ElementsCollection adminSettingsTabs() {
    open(EngineUrl.createProcessUrl("portal/1549F58C18A6C562/PortalManagement.ivp"));
    return $$(".admin-setting-tab .ui-tabs-nav li").shouldHave(sizeGreaterThan(0), Duration.ofSeconds(60));
  }
}
