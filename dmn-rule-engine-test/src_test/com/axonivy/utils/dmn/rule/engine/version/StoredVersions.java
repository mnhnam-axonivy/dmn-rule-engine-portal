package com.axonivy.utils.dmn.rule.engine.version;

import java.io.IOException;

import org.apache.commons.io.FileUtils;

import ch.ivyteam.ivy.scripting.objects.File;

public final class StoredVersions {

  private StoredVersions() {}

  /** Of the application of the test: {@link VersionStore#current()} keeps them between the tests. */
  public static void delete() throws IOException {
    FileUtils.deleteDirectory(new File("dmn-rule-engine", false).getJavaFile());
  }
}
