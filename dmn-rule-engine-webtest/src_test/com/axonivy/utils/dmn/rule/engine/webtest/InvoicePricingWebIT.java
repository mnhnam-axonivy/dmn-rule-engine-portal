package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.Condition.text;

import org.junit.jupiter.api.Test;

import com.axonivy.ivy.webtest.IvyWebTest;
import com.axonivy.utils.dmn.rule.engine.webtest.page.InvoicePricingPage;

@IvyWebTest(browser = "chrome")
class InvoicePricingWebIT {

  @Test
  void applyRules_showsTheDiscountTheRulesDecide() {
    InvoicePricingPage.discountReason().shouldHave(text("Silver customer"));
  }
}
