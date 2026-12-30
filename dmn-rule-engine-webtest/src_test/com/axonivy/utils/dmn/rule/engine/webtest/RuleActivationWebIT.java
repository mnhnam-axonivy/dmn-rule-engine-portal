package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.CollectionCondition.exactTexts;
import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.InvoicePricingPage;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleEditorPage;

@IvyWebTest(browser = "chrome")
class RuleActivationWebIT {

  private static final String RULE = "invoice-discount";
  private static final String REASON = "&quot;Silver customer&quot;";
  private static final String OTHER_REASON = "&quot;Silver customer of the Portal&quot;";
  private static final String NEW_INPUT = "<inputData id=\"_extra\" name=\"extra\">"
      + "<variable id=\"_extra_variable\" name=\"extra\" typeRef=\"string\"/></inputData></definitions>";
  private static final String NEW_INPUT_CHANGE = "the model has the new input 'extra', which no decision needs";

  private RuleDashboardPage dashboard;

  @BeforeEach
  void openDashboard(WebAppFixture fixture) {
    fixture.login("ruleadmin", "ruleadmin");
    StoredVersions.delete();
    RuleEditorPage.keepEditor();
    dashboard = RuleDashboardPage.open();
  }

  @Test
  void activate_makesADraftLive_forTheProcesses() {
    saveDraft(REASON, OTHER_REASON);
    InvoicePricingPage.discountReason().shouldHave(exactText("Silver customer"));

    dashboard = RuleDashboardPage.open();
    dashboard.showDetails(RULE);
    dashboard.activateButton(2).click();

    dashboard.notices().shouldHave(exactTexts(
        "Version 2 of invoice-discount is live. The processes use it from their next evaluation."));
    dashboard.version(2).shouldHave(text("Live"), text("by ruleadmin"));
    dashboard.version(1).shouldHave(text("Retired"));
    dashboard.rule(RULE).shouldHave(text("Version 2"));
    InvoicePricingPage.discountReason().shouldHave(exactText("Silver customer of the Portal"));
  }

  @Test
  void activate_isDisabled_forAVersionThatChangesTheFields() {
    saveDraft("</definitions>", NEW_INPUT);

    dashboard.showDetails(RULE);

    dashboard.version(2).shouldHave(text("Cannot go live, it changes the fields of the rule:"), text(NEW_INPUT_CHANGE));
    dashboard.activateButton(2).shouldBe(disabled);
  }

  @ParameterizedTest
  @MethodSource("savesToActivate")
  void saveAndActivate_makesTheVersionLive_unlessItChangesTheFields(String from, String to, String status,
      List<String> notices) {
    var editor = dashboard.edit(RULE);
    editor.change(from, to);

    editor.saveAndActivate();

    editor.notices().shouldHave(exactTexts(notices));
    editor.state().shouldHave(text("Version 2"), text(status));
  }

  @SuppressWarnings("unused")
  private static Stream<Arguments> savesToActivate() {
    return Stream.of(
        argumentSet("other rows", REASON, OTHER_REASON, "Live",
            List.of("Version 2 of invoice-discount is live. The processes use it from their next evaluation.")),
        argumentSet("a new input", "</definitions>", NEW_INPUT, "Draft",
            List.of("Version 2 of invoice-discount is saved as draft, but not activated: "
                + "it changes the fields that the processes use.", NEW_INPUT_CHANGE)));
  }

  private void saveDraft(String from, String to) {
    var editor = dashboard.edit(RULE);
    editor.change(from, to);
    editor.saveAsDraft();
    editor.state().shouldHave(text("Version 2"));
    editor.close();
  }
}
