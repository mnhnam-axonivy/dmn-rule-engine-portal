package com.axonivy.utils.dmn.rule.engine.webtest.page;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

import org.openqa.selenium.By;

import com.axonivy.ivy.webtest.engine.EngineUrl;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;

public class InvoicePricingPage {

  /** @return the reason of the discount that the rule invoice-discount decides for the sample invoice */
  public static SelenideElement discountReason() {
    Selenide.open(EngineUrl.createProcessUrl("dmn-rule-engine-demo/8531ACB2F4A8CCF6/priceInvoice.ivp"));
    $(By.id("form:apply")).shouldBe(visible).click();
    return $(By.id("discountReason"));
  }
}
