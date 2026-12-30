package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.ivy.webtest.engine.EngineUrl;

@IvyWebTest(browser = "chrome")
class InvoicePricingWebIT {

  @Test
  void applyRules_showsTheDiscountTheRulesDecide() {
    open(EngineUrl.createProcessUrl("dmn-rule-engine-demo/8531ACB2F4A8CCF6/priceInvoice.ivp"));

    $(By.id("form:apply")).shouldBe(visible).click();

    $(By.id("discountReason")).shouldHave(text("Silver customer"));
  }
}
