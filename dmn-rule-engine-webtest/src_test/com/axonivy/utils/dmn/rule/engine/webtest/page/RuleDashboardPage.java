package com.axonivy.utils.dmn.rule.engine.webtest.page;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

import com.axonivy.ivy.webtest.engine.EngineUrl;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;

public class RuleDashboardPage {

  public static RuleDashboardPage open() {
    Selenide.open(EngineUrl.createProcessUrl("dmn-rule-engine-dashboard/994C4211DA6DFFE7/dashboard.ivp"));
    return new RuleDashboardPage();
  }

  public ElementsCollection ruleNames() {
    return $$("[id$=':rules_data'] td:first-child .font-medium");
  }

  public SelenideElement rule(String name) {
    return ruleNames().findBy(exactText(name)).closest("tr");
  }

  public void filterByName(String name) {
    $("[id$=':rules'] .ui-column-filter").setValue(name);
  }

  public void sortByName() {
    $("[id$=':rules'] .ui-sortable-column .ui-column-title").click();
  }

  public void refresh() {
    $("[id$=':refresh']").click();
  }

  public RuleEditorPage view(String rule) {
    rule(rule).$("[id$=':view']").click();
    return new RuleEditorPage();
  }

  public RuleEditorPage edit(String rule) {
    rule(rule).$("[id$=':edit']").click();
    return new RuleEditorPage();
  }

  public SelenideElement showDetails(String rule) {
    ruleNames().findBy(exactText(rule)).click();
    return details().shouldBe(visible);
  }

  public SelenideElement details() {
    return $("#details-form");
  }

  public ElementsCollection decisions() {
    return $$("[id$=':decisions_data'] tr");
  }

  public ElementsCollection notices() {
    return details().$$(".ui-staticmessage");
  }

  public ElementsCollection versions() {
    return $$("[id$=':versions_data'] tr");
  }

  public SelenideElement version(int version) {
    return $$("[id$=':versions_data'] td:first-child").findBy(exactText(String.valueOf(version))).closest("tr");
  }

  public SelenideElement activateButton(int version) {
    return version(version).$("[id$=':activate']");
  }

  public RuleEditorPage viewVersion(int version) {
    version(version).$("[id$=':view-version']").click();
    return new RuleEditorPage();
  }

  public RuleEditorPage editVersion(int version) {
    version(version).$("[id$=':edit-version']").click();
    return new RuleEditorPage();
  }

  public void rollBack() {
    $("[id$=':rollback']").click();
  }
}
