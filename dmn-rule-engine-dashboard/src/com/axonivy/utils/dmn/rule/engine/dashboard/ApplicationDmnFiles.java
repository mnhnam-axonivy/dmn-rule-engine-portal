package com.axonivy.utils.dmn.rule.engine.dashboard;

import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

import com.axonivy.utils.dmn.rule.engine.project.DmnFile;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.app.Application;

final class ApplicationDmnFiles {

  private ApplicationDmnFiles() {}

  /** Of every project of the application, sorted by model; the first project with a model wins. */
  static List<DmnFile> list() {
    var files = new TreeMap<String, DmnFile>();
    Application.current().projects().all().forEach(project -> {
      try (var loader = new DmnFileLoader(project.model())) {
        loader.list().forEach(file -> files.putIfAbsent(file.model(), file));
      }
    });
    return List.copyOf(files.values());
  }

  static Optional<DmnFile> find(String model) {
    return list().stream().filter(file -> file.model().equals(model)).findFirst();
  }
}
