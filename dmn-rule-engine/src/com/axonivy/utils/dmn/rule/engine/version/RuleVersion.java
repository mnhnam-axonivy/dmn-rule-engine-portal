package com.axonivy.utils.dmn.rule.engine.version;

import java.io.Serializable;
import java.time.Instant;

/** @param author null for the file of a project */
public record RuleVersion(int version, VersionStatus status, VersionSource source, String author, String description,
    Instant createdAt) implements Serializable {

  RuleVersion with(VersionStatus changed) {
    return new RuleVersion(version, changed, source, author, description, createdAt);
  }
}
