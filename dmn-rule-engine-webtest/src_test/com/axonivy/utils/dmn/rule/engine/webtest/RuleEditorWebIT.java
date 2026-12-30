package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.CollectionCondition.exactTexts;
import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.hidden;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.confirm;
import static com.codeborne.selenide.Selenide.dismiss;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.WebAppFixture;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleDashboardPage;
import com.axonivy.utils.dmn.rule.engine.webtest.page.RuleEditorPage;

@IvyWebTest(browser = "chrome")
class RuleEditorWebIT {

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
  void view_showsTheRuleReadOnly_andCloseShowsTheListAgain() {
    var editor = dashboard.view(RULE);

    editor.bar().shouldHave(text(RULE), text("Read-only"));
    editor.shouldShowNode("invoice_discount");
    editor.shouldHavePalette(false);

    editor.close();
    dashboard.rule(RULE).shouldBe(visible);
  }

  @Test
  void check_saysWhatTheDmnEngineFinds_withoutSaving() {
    var editor = dashboard.edit(RULE);
    editor.shouldHavePalette(true);

    editor.check();

    editor.notices().first().shouldHave(text("The rule invoice-discount is valid."));
    editor.state().shouldHave(text("Version 1"));
  }

  @ParameterizedTest
  @MethodSource("savesWithoutANewVersion")
  void saveAsDraft_storesNoVersion(Consumer<RuleEditorPage> change, String notice) {
    var editor = dashboard.edit(RULE);
    change.accept(editor);

    editor.saveAsDraft();

    editor.notices().first().shouldHave(text(notice));
    RuleDashboardPage.open().showDetails(RULE);
    dashboard.versions().shouldHave(size(1));
  }

  @SuppressWarnings("unused")
  private static Stream<Arguments> savesWithoutANewVersion() {
    Consumer<RuleEditorPage> nothing = editor -> {};
    Consumer<RuleEditorPage> error = editor -> editor.change("<text>22</text>", "<text>22 +* 3</text>");
    return Stream.of(
        argumentSet("without a change", nothing,
            "Nothing changed: version 1 of invoice-discount has this content. No new version is created."),
        argumentSet("of a rule with an error", error, "The rule invoice-discount has errors:"));
  }

  @Test
  void saveAsDraft_storesANewVersion_toViewOrChange() {
    var editor = dashboard.edit(RULE);
    editor.change("<text>22</text>", "<text>23</text>");
    editor.describe("Platinum 23 %");

    editor.saveAsDraft();

    editor.notices().shouldHave(exactTexts(
        "Version 2 of invoice-discount is saved as draft. The processes keep using the live version."));
    editor.state().shouldHave(text("Version 2"), text("Draft"));
    editor.close();
    dashboard.showDetails(RULE);
    dashboard.versions().shouldHave(size(2));
    dashboard.version(2).shouldHave(text("Draft"), text("Portal"), text("ruleadmin"), text("Platinum 23 %"));
    dashboard.version(1).shouldHave(text("Live"), text("Project"));

    var view = dashboard.viewVersion(2);
    view.bar().shouldHave(text("Version 2"), text("Read-only"));
    view.dmn().shouldHave(value("<text>23</text>"));
    view.close();
    dashboard.showDetails(RULE);
    var edit = dashboard.editVersion(1);
    edit.state().shouldHave(text("Version 1"));
    edit.saveAsDraftButton().should(exist);
  }

  @Test
  void close_asksBeforeDroppingUnsavedChanges() {
    var editor = dashboard.edit(RULE);
    editor.unsavedChanges().shouldBe(hidden);
    editor.moveNode("invoice");
    editor.unsavedChanges().shouldBe(visible);

    editor.close();
    assertThat(dismiss()).isEqualTo("Your changes are not saved. Close the editor anyway?");
    editor.bar().shouldBe(visible);

    editor.close();
    confirm();
    dashboard.rule(RULE).shouldBe(visible);
  }
}
