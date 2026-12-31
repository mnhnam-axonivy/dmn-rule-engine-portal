package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.util.stream.Collectors;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

@Named
@RequestScoped
public class RuleDisplayBean {

  public String decisions(Rule rule) {
    return rule.decisions().stream().map(Rule.Decision::name).collect(Collectors.joining(", "));
  }
}
