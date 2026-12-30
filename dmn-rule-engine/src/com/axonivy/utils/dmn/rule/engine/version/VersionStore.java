package com.axonivy.utils.dmn.rule.engine.version;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.utils.JsonUtils;

import ch.ivyteam.ivy.scripting.objects.File;

/**
 * The versions of the rules of an application, in its file area. The file of the project is a version of its rule.
 * <pre>
 * dmn-rule-engine/discount/versions.json
 * dmn-rule-engine/discount/1.dmn
 * </pre>
 * Changes are serialized within this engine only: the nodes of a cluster are not coordinated.
 */
public final class VersionStore {

  private interface Errors {
    String NO_FILE_AREA = "Cannot find the file area of the application: %s";
    String INVALID_MODEL = "'%s' is not the name of a model.";
    String NO_VERSION = "Model '%s' has no version %d.";
    String UNREADABLE = "Cannot read %s: %s";
    String UNWRITABLE = "Cannot write %s: %s";
  }

  private static final String FOLDER = "dmn-rule-engine";
  private static final String INDEX = "versions.json";
  private static final String TEMPORARY = ".tmp";
  private static final String DMN_EXTENSION = ".dmn";
  private static final Object CHANGES = new Object();

  private final Path root;

  public VersionStore(Path root) {
    this.root = root;
  }

  /** In the file area of the application. */
  public static VersionStore current() {
    try {
      return new VersionStore(new File(FOLDER, false).getJavaFile().toPath().toAbsolutePath());
    } catch (IOException ex) {
      throw new RuleEngineException(Errors.NO_FILE_AREA.formatted(ex), ex);
    }
  }

  /** The newest first. */
  public List<RuleVersion> versions(String model) {
    var index = index(model);
    if (!Files.isRegularFile(index)) {
      return List.of();
    }
    return List.of(JsonUtils.fromJson(read(index), RuleVersion[].class));
  }

  public String content(String model, int version) {
    var file = dmn(model, version);
    if (!Files.isRegularFile(file)) {
      throw new RuleEngineException(Errors.NO_VERSION.formatted(model, version));
    }
    return read(file);
  }

  /** @return the version with this DMN; the line endings do not count */
  public Optional<RuleVersion> find(String model, String dmn) {
    var wanted = unixLines(dmn);
    return versions(model).stream().filter(each -> content(model, each.version()).equals(wanted)).findFirst();
  }

  /** As a draft of the Portal. */
  public RuleVersion save(String model, String dmn, String author, String description) {
    synchronized (CHANGES) {
      var versions = new ArrayList<>(versions(model));
      var draft = add(model, versions, dmn, VersionSource.PORTAL, author, description);
      writeIndex(model, versions);
      return draft;
    }
  }

  /** The file of the project is a version of its rule, and the live one. */
  public void syncProjectFile(String model, String dmn) {
    synchronized (CHANGES) {
      var versions = new ArrayList<>(versions(model));
      var wanted = unixLines(dmn);
      var known = versions.stream()
          .filter(each -> each.source() == VersionSource.PROJECT && content(model, each.version()).equals(wanted))
          .findFirst();
      if (known.filter(each -> each.status() == VersionStatus.LIVE).isPresent()) {
        return;
      }
      var file = known.orElseGet(() -> add(model, versions, dmn, VersionSource.PROJECT, null, null)).version();
      writeIndex(model, versions.stream().map(each -> each.with(statusBeside(each, file))).toList());
    }
  }

  private static VersionStatus statusBeside(RuleVersion version, int live) {
    if (version.version() == live) {
      return VersionStatus.LIVE;
    }
    return version.status() == VersionStatus.LIVE ? VersionStatus.RETIRED : version.status();
  }

  /** As a draft. The file first: a version that is listed always has its file. */
  private RuleVersion add(String model, List<RuleVersion> versions, String dmn, VersionSource source, String author,
      String description) {
    var number = versions.isEmpty() ? 1 : versions.get(0).version() + 1;
    var added = new RuleVersion(number, VersionStatus.DRAFT, source, author, description, Instant.now());
    write(dmn(model, number), unixLines(dmn));
    versions.add(0, added);
    return added;
  }

  /** A browser sends the DMN of the editor with other line endings than the file has. */
  private static String unixLines(String dmn) {
    return dmn.replace("\r\n", "\n");
  }

  /** A reader sees the old or the new file, never half of it. */
  private void writeIndex(String model, List<RuleVersion> versions) {
    var index = index(model);
    var temporary = index.resolveSibling(INDEX + TEMPORARY);
    write(temporary, JsonUtils.toJson(versions));
    try {
      try {
        Files.move(temporary, index, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException ex) {
        Files.move(temporary, index, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException ex) {
      throw new RuleEngineException(Errors.UNWRITABLE.formatted(index, ex), ex);
    }
  }

  private Path index(String model) {
    return folder(model).resolve(INDEX);
  }

  private Path dmn(String model, int version) {
    return folder(model).resolve(version + DMN_EXTENSION);
  }

  /** A model is the name of a .dmn file, so its folder is a child of the root. */
  private Path folder(String model) {
    var folder = root.resolve(model).normalize();
    if (!root.equals(folder.getParent())) {
      throw new RuleEngineException(Errors.INVALID_MODEL.formatted(model));
    }
    return folder;
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException ex) {
      throw new RuleEngineException(Errors.UNREADABLE.formatted(file, ex), ex);
    }
  }

  private static void write(Path file, String content) {
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(file, content);
    } catch (IOException ex) {
      throw new RuleEngineException(Errors.UNWRITABLE.formatted(file, ex), ex);
    }
  }
}
