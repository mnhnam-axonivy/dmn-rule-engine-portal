package com.axonivy.utils.dmn.rule.engine.version;

import java.io.Serializable;
import java.time.Instant;

/**
 * @param author null for the file of a project
 * @param activatedBy who made it live; null if its project did, or if it never was live
 * @param previousVersion the version that was live before this one
 */
public record RuleVersion(int version, VersionStatus status, VersionSource source, String author, String description,
    Instant createdAt, String activatedBy, Instant activatedAt, Integer previousVersion) implements Serializable {

  static RuleVersion draft(int version, VersionSource source, String author, String description) {
    return new RuleVersion(version, VersionStatus.DRAFT, source, author, description, Instant.now(), null, null, null);
  }

  RuleVersion live(String user, Integer previous) {
    return new RuleVersion(version, VersionStatus.LIVE, source, author, description, createdAt, user, Instant.now(),
        previous);
  }

  RuleVersion retired() {
    return new RuleVersion(version, VersionStatus.RETIRED, source, author, description, createdAt, activatedBy,
        activatedAt, previousVersion);
  }
}
