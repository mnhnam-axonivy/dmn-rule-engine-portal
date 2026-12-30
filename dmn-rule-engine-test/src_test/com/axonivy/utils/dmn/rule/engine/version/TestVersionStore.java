package com.axonivy.utils.dmn.rule.engine.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;

class TestVersionStore {

  @TempDir
  private Path directory;

  private VersionStore store;

  @BeforeEach
  void createStore() {
    store = new VersionStore(directory.resolve("dmn-rule-engine"));
  }

  @Test
  void syncProjectFile_makesTheFileOfTheProjectTheLiveVersion() {
    store.syncProjectFile("discount", "<first>\r\n</first>");
    store.syncProjectFile("discount", "<first>\n</first>");
    assertThat(store.versions("discount")).as("the same file is one version")
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::source, RuleVersion::author)
        .containsExactly(tuple(1, VersionStatus.LIVE, VersionSource.PROJECT, null));

    store.syncProjectFile("discount", "<second/>");
    assertThat(statuses()).as("a changed file")
        .containsExactly(tuple(2, VersionStatus.LIVE), tuple(1, VersionStatus.RETIRED));

    store.syncProjectFile("discount", "<first>\n</first>");
    assertThat(statuses()).as("the first file again")
        .containsExactly(tuple(2, VersionStatus.RETIRED), tuple(1, VersionStatus.LIVE));
  }

  @Test
  void save_storesADraftOfThePortal_besideTheLiveVersion() {
    store.syncProjectFile("discount", "<first/>");

    var draft = store.save("discount", "<second/>", "ann", "10 %");

    assertThat(draft)
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::source, RuleVersion::author,
            RuleVersion::description)
        .containsExactly(2, VersionStatus.DRAFT, VersionSource.PORTAL, "ann", "10 %");
    assertThat(draft.createdAt()).isNotNull();
    assertThat(statuses()).as("the newest first")
        .containsExactly(tuple(2, VersionStatus.DRAFT), tuple(1, VersionStatus.LIVE));
    assertThat(store.content("discount", 2)).isEqualTo("<second/>");
    assertThat(store.versions("other")).isEmpty();
  }

  @Test
  void activate_makesAVersionLive_andRetiresTheLiveOne() {
    store.syncProjectFile("discount", "<first/>");
    store.save("discount", "<second/>", "ann", null);

    var activated = store.activate("discount", 2, "bob");
    var again = store.activate("discount", 2, "carl");

    assertThat(again).as("it is live already").isEqualTo(activated);
    assertThat(activated.activatedAt()).isNotNull();
    assertThat(store.live("discount")).contains(activated);
    assertThat(store.versions("discount"))
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::activatedBy, RuleVersion::previousVersion)
        .containsExactly(tuple(2, VersionStatus.LIVE, "bob", 1), tuple(1, VersionStatus.RETIRED, null, null));
  }

  @Test
  void syncProjectFile_addsADraft_onceAUserActivatedAVersion() {
    store.syncProjectFile("discount", "<first/>");
    store.save("discount", "<second/>", "ann", null);
    store.activate("discount", 2, "ann");

    store.syncProjectFile("discount", "<third/>");
    store.syncProjectFile("discount", "<third/>");

    assertThat(store.versions("discount")).extracting(RuleVersion::version, RuleVersion::status, RuleVersion::source)
        .containsExactly(tuple(3, VersionStatus.DRAFT, VersionSource.PROJECT),
            tuple(2, VersionStatus.LIVE, VersionSource.PORTAL), tuple(1, VersionStatus.RETIRED, VersionSource.PROJECT));
  }

  @Test
  void rollback_makesTheVersionLiveThatWasLiveBefore_untilNoneIsLeft() {
    store.syncProjectFile("discount", "<first/>");
    for (int version = 2; version <= 3; version++) {
      store.save("discount", "<dmn" + version + "/>", "ann", null);
      store.activate("discount", version, "ann");
    }

    assertThat(store.rollback("discount", "bob")).map(RuleVersion::version).contains(2);
    assertThat(store.versions("discount"))
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::activatedBy, RuleVersion::previousVersion,
            RuleVersion::rolledBackBy)
        .containsExactly(tuple(3, VersionStatus.RETIRED, "ann", 2, "bob"), tuple(2, VersionStatus.LIVE, "bob", 1, null),
            tuple(1, VersionStatus.RETIRED, null, null, null));
    assertThat(store.versions("discount").get(0).rolledBackAt()).isNotNull();

    assertThat(store.rollback("discount", "bob")).map(RuleVersion::version).contains(1);
    assertThat(store.rollback("discount", "bob")).as("no version was live before the first").isEmpty();
    assertThat(statuses()).containsExactly(tuple(3, VersionStatus.RETIRED), tuple(2, VersionStatus.RETIRED),
        tuple(1, VersionStatus.LIVE));
  }

  @Test
  void find_knowsAVersionByItsDmn_whateverTheLineEndings() {
    store.save("discount", "<a>\n</a>", "ann", null);

    assertThat(store.find("discount", "<a>\r\n</a>")).map(RuleVersion::version).contains(1);
    assertThat(store.find("discount", "<b/>")).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void refusesWithAReadableMessage(Consumer<VersionStore> call, String message) {
    store.save("discount", "<dmn/>", "ann", null);

    assertThatThrownBy(() -> call.accept(store)).isInstanceOf(RuleEngineException.class).hasMessage(message);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> refusals() {
    return Stream.of(
        refusal("the content of an unknown version", store -> store.content("discount", 7),
            "Model 'discount' has no version 7."),
        refusal("to activate an unknown version", store -> store.activate("discount", 8, "ann"),
            "Model 'discount' has no version 8."),
        refusal("a model outside of its folder", store -> store.versions("../discount"),
            "'../discount' is not the name of a model."));
  }

  private static Arguments refusal(String name, Consumer<VersionStore> call, String message) {
    return argumentSet(name, call, message);
  }

  private List<Tuple> statuses() {
    return store.versions("discount").stream().map(each -> tuple(each.version(), each.status())).toList();
  }
}
