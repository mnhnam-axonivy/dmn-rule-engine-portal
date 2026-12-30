package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.io.Serializable;
import java.util.List;

import com.axonivy.utils.dmn.rule.engine.version.RuleVersion;

/** @param fieldChanges what keeps the version from going live; empty if it can, or if it is live */
public record VersionRow(RuleVersion version, List<String> fieldChanges) implements Serializable {}
