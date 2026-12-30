package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;

/** @param severity of a PrimeFaces message */
public record Notice(String severity, String text) implements Serializable {

  public static Notice info(String text) {
    return new Notice("info", text);
  }

  public static Notice warn(String text) {
    return new Notice("warn", text);
  }

  public static Notice error(String text) {
    return new Notice("error", text);
  }
}
