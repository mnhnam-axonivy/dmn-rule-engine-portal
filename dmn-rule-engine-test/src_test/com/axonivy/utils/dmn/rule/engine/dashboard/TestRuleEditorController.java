package com.axonivy.utils.dmn.rule.engine.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.version.RuleVersion;
import com.axonivy.utils.dmn.rule.engine.version.StoredVersions;
import com.axonivy.utils.dmn.rule.engine.version.VersionSource;
import com.axonivy.utils.dmn.rule.engine.version.VersionStatus;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestRuleEditorController {

  @AfterEach
  void forgetTheVersions() throws IOException {
    StoredVersions.delete();
  }

  @Test
  void open_showsTheLiveVersion_orTheVersionAsked() {
    var live = RuleEditorController.open("discount", 0, true);
    assertThat(live.getDmn()).as("the file of the project").isEqualToNormalizingNewlines(DmnModels.discount());
    assertThat(live.getVersion())
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::source)
        .containsExactly(1, VersionStatus.LIVE, VersionSource.PROJECT);
    assertThat(live.isReadOnly()).isTrue();

    VersionStore.current().save("discount", DmnModels.TWO_DECISIONS, "ann", null);
    var draft = RuleEditorController.open("discount", 2, false);
    assertThat(draft.getDmn()).isEqualTo(DmnModels.TWO_DECISIONS);
    assertThat(draft.getVersion().status()).isEqualTo(VersionStatus.DRAFT);
    assertThat(draft.isReadOnly()).isFalse();
    assertThat(draft.getNotices()).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("unknown")
  void open_saysWhatIsMissing(String model, int version, String message) {
    var editor = RuleEditorController.open(model, version, true);

    assertThat(editor.getDmn()).isNull();
    assertThat(editor.getNotices()).containsExactly(Notice.error(message));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> unknown() {
    return Stream.of(
        argumentSet("an unknown rule", "no-such-rule", 0, "No project of this application has a rule no-such-rule."),
        argumentSet("an unknown version", "discount", 7, "The rule discount has no version 7."));
  }

  @Test
  void check_saysWhatTheDmnEngineFound_andStoresNothing() {
    var editor = RuleEditorController.open("discount", 0, false);

    editor.check();
    assertThat(editor.getNotices()).first().isEqualTo(Notice.info("The rule discount is valid."));
    assertThat(editor.getNotices()).extracting(Notice::severity).doesNotContain("error");

    editor.setDmn(DmnModels.INVALID_FEEL);
    editor.check();
    assertThat(editor.getNotices()).first().isEqualTo(Notice.error("The rule discount has errors:"));
    assertThat(editor.getNotices()).extracting(Notice::text)
        .anySatisfy(text -> assertThat(text).contains("Error compiling FEEL expression 'a * * 2'"));
    assertThat(editor.isSaved()).isFalse();
    assertThat(VersionStore.current().versions("discount")).hasSize(1);
  }

  @Test
  void save_storesADraft_andTheLiveVersionStays() {
    var editor = RuleEditorController.open("discount", 0, false);
    editor.setDmn(DmnModels.TWO_DECISIONS);
    editor.setDescription(" Gold 20 ");

    editor.save();

    assertThat(editor.isSaved()).isTrue();
    assertThat(editor.getNotices()).containsExactly(
        Notice.info("Version 2 of discount is saved as draft. The processes keep using the live version."));
    assertThat(editor.getVersion().version()).as("the editor shows the draft").isEqualTo(2);
    assertThat(editor.getDescription()).as("ready for the next change").isNull();
    assertThat(VersionStore.current().versions("discount"))
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::author, RuleVersion::description)
        .containsExactly(tuple(2, VersionStatus.DRAFT, Ivy.session().getSessionUserName(), "Gold 20"),
            tuple(1, VersionStatus.LIVE, null, null));
  }

  @Test
  void save_withoutAChange_createsNoVersion() {
    var editor = RuleEditorController.open("discount", 0, false);
    editor.setDmn(editor.getDmn().replace("\n", "\r\n"));

    editor.save();

    assertThat(editor.getNotices()).containsExactly(
        Notice.info("Nothing changed: version 1 of discount has this content. No new version is created."));
    assertThat(VersionStore.current().versions("discount")).hasSize(1);
  }

  @Test
  void save_refusesARuleWithErrors() {
    var editor = RuleEditorController.open("discount", 0, false);
    editor.setDmn(DmnModels.INVALID_FEEL);

    editor.save();

    assertThat(editor.isSaved()).isFalse();
    assertThat(editor.getNotices()).first().isEqualTo(Notice.error("The rule discount has errors:"));
    assertThat(VersionStore.current().versions("discount")).hasSize(1);
  }
}
