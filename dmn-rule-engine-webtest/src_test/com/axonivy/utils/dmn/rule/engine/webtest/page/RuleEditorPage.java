package com.axonivy.utils.dmn.rule.engine.webtest.page;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.hidden;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.$x;
import static com.codeborne.selenide.Selenide.actions;
import static com.codeborne.selenide.Selenide.executeAsyncJavaScript;
import static com.codeborne.selenide.Selenide.switchTo;

import java.time.Duration;
import java.util.Map;

import org.openqa.selenium.chromium.HasCdp;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;

public class RuleEditorPage {

  private static final Duration LOAD = Duration.ofSeconds(60);

  /** rule-editor.js keeps the DMN editor to itself: remember it and its file, to change the DMN as a user would. */
  private static final String KEEP_EDITOR = """
      Object.defineProperty(window, 'DmnEditor', { configurable: true,
        get() { return window.kie; },
        set(kie) {
          const open = kie.open;
          kie.open = options => {
            window.dmnFile = options.initialFileNormalizedPosixPathRelativeToTheWorkspaceRoot;
            return window.dmnEditor = open.call(kie, options);
          };
          window.kie = kie;
        }
      });""";

  private static final String CHANGE = """
      const [from, to, done] = arguments;
      window.dmnEditor.getContent()
        .then(xml => xml.includes(from) ? window.dmnEditor.setContent(window.dmnFile, xml.replace(from, to)) : Promise.reject('no ' + from))
        .then(() => done(null), problem => done(String(problem)));""";

  RuleEditorPage() {
    $(".rule-editor").should(exist, LOAD);
    $(".rule-editor-loading").shouldBe(hidden, LOAD);
  }

  /** Call it before an editor opens that a test changes the DMN in. */
  public static void keepEditor() {
    ((HasCdp) WebDriverRunner.getWebDriver()).executeCdpCommand("Page.addScriptToEvaluateOnNewDocument",
        Map.of("source", KEEP_EDITOR));
  }

  /** The name of the rule, its version and whether it is read-only. */
  public SelenideElement bar() {
    return $(".rule-editor > div");
  }

  public SelenideElement state() {
    return $("[id$=':state']");
  }

  public SelenideElement unsavedChanges() {
    return $(".rule-editor-dirty");
  }

  /** As the server gave it to the editor. */
  public SelenideElement dmn() {
    return $(".rule-editor-dmn");
  }

  public ElementsCollection notices() {
    return $$("[id$=':notices'] .ui-staticmessage");
  }

  public SelenideElement saveAsDraftButton() {
    return $("[id$=':save-draft']");
  }

  public void change(String from, String to) {
    String problem = executeAsyncJavaScript(CHANGE, from, to);
    if (problem != null) {
      throw new IllegalStateException(problem);
    }
  }

  public void describe(String change) {
    $("[id$=':description']").setValue(change);
  }

  public void check() {
    $("[id$=':check']").click();
  }

  public void saveAsDraft() {
    saveAsDraftButton().click();
  }

  public void saveAndActivate() {
    $("[id$=':save-activate']").click();
  }

  public void close() {
    $("[id$=':close']").click();
  }

  public void shouldShowNode(String name) {
    switchTo().frame(diagram());
    node(name).shouldBe(visible, LOAD);
    switchTo().defaultContent();
  }

  public void shouldHavePalette(boolean palette) {
    switchTo().frame(diagram());
    $(".kie-dmn-editor--palette").shouldBe(palette ? visible : hidden);
    switchTo().defaultContent();
  }

  /** A change of the diagram, which the editor reports as unsaved. */
  public void moveNode(String name) {
    switchTo().frame(diagram());
    var label = node(name).shouldBe(visible, LOAD);
    var drag = actions().moveToElement(label, 0, -25).clickAndHold();
    for (int step = 0; step < 8; step++) {
      drag = drag.moveByOffset(10, 4);
    }
    drag.release().perform();
    switchTo().defaultContent();
  }

  private static SelenideElement diagram() {
    return $(".rule-editor-container iframe");
  }

  private static SelenideElement node(String name) {
    return $x("//*[not(*) and normalize-space()='" + name + "']");
  }
}
