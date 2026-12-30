package com.axonivy.utils.dmn.rule.engine.webtest.page;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.hidden;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$x;
import static com.codeborne.selenide.Selenide.switchTo;

import java.time.Duration;

import com.codeborne.selenide.SelenideElement;

public class RuleEditorPage {

  private static final Duration LOAD = Duration.ofSeconds(60);

  RuleEditorPage() {
    $(".rule-editor").should(exist, LOAD);
    $(".rule-editor-loading").shouldBe(hidden, LOAD);
  }

  /** The name of the rule, its version and whether it is read-only. */
  public SelenideElement bar() {
    return $(".rule-editor > div");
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

  private static SelenideElement diagram() {
    return $(".rule-editor-container iframe");
  }

  private static SelenideElement node(String name) {
    return $x("//*[not(*) and normalize-space()='" + name + "']");
  }
}
