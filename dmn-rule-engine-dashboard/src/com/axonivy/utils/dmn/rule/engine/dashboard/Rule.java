package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;
import java.util.List;

/** @param problem why the DMN engine cannot read the file, else null */
public record Rule(String name, String project, List<Decision> decisions, String problem) implements Serializable {

  public record Decision(String name, List<Field> inputs, String type) implements Serializable {}

  public record Field(String name, String type) implements Serializable {}
}
