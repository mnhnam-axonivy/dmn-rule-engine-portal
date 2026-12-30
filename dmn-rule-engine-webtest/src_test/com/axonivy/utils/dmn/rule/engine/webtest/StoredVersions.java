package com.axonivy.utils.dmn.rule.engine.webtest;

import static com.codeborne.selenide.Selenide.open;

import com.axonivy.ivy.webtest.engine.EngineUrl;

final class StoredVersions {

  private StoredVersions() {}

  /** The dashboard keeps them between the tests. */
  static void delete() {
    open(EngineUrl.createProcessUrl("dmn-rule-engine-webtest/19F3A7C2D4E5B601/deleteRuleVersions.ivp"));
  }
}
