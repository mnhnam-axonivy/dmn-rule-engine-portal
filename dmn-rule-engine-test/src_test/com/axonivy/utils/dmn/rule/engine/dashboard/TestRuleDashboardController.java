package com.axonivy.utils.dmn.rule.engine.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.core.DmnResult;
import com.axonivy.utils.dmn.rule.engine.core.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.dashboard.Rule.Field;
import com.axonivy.utils.dmn.rule.engine.version.RuleVersion;
import com.axonivy.utils.dmn.rule.engine.version.StoredVersions;
import com.axonivy.utils.dmn.rule.engine.version.VersionSource;
import com.axonivy.utils.dmn.rule.engine.version.VersionStatus;
import com.axonivy.utils.dmn.rule.engine.version.VersionStore;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestRuleDashboardController {

  /** Suppliers: a provider of arguments cannot read the file of the project. */
  private static final Supplier<String> OTHER_ROWS =
      () -> DmnModels.discount().replace("<text>15</text>", "<text>20</text>");
  private static final Supplier<String> OTHER_FIELDS = () -> DmnModels.TWO_DECISIONS;

  @AfterEach
  void useTheRealEngine_andForgetTheVersions() throws IOException {
    RuleEngine.engine(null);
    StoredVersions.delete();
  }

  @Test
  void rules_areTheDmnFilesOfTheProjectsOfTheApplication() {
    var rules = new RuleDashboardController().getRules();

    assertThat(rules).extracting(Rule::name, Rule::project).containsExactly(
        tuple("discount", "dmn-rule-engine-test"),
        tuple("insurance", "dmn-rule-engine-test"),
        tuple("invoice-discount", "dmn-rule-engine-demo"),
        tuple("invoice-discount-unique", "dmn-rule-engine-demo"),
        tuple("unreadable", "dmn-rule-engine-test"));
  }

  @Test
  void rule_hasItsDecisions_withTheirInputsAndTheTypeOfTheResult() {
    var decisions = rule("discount").decisions();

    assertThat(decisions).hasSize(1);
    assertThat(decisions.get(0).name()).isEqualTo("discount");
    assertThat(decisions.get(0).type()).isEqualTo("number");
    assertThat(decisions.get(0).inputs()).containsExactlyInAnyOrder(
        new Field("purchaseAmount", "number"), new Field("type", "string"), new Field("country", "string"));
  }

  @Test
  void rule_hasItsVersions_theFileOfTheProjectIsTheFirst() {
    var dashboard = new RuleDashboardController();
    VersionStore.current().save("discount", DmnModels.TWO_DECISIONS, "ann", "two decisions");

    dashboard.load();
    dashboard.setSelected(rule(dashboard, "discount"));
    dashboard.showDetails();

    assertThat(dashboard.getSelected().versions()).isEqualTo(2);
    assertThat(dashboard.getVersions()).extracting(VersionRow::version)
        .extracting(RuleVersion::version, RuleVersion::status, RuleVersion::source, RuleVersion::author,
            RuleVersion::description)
        .containsExactly(tuple(2, VersionStatus.DRAFT, VersionSource.PORTAL, "ann", "two decisions"),
            tuple(1, VersionStatus.LIVE, VersionSource.PROJECT, null, null));
  }

  @ParameterizedTest
  @MethodSource("activations")
  void activate_makesAVersionLive_unlessItChangesTheFields(Supplier<String> dmn, int live, List<String> fieldChanges,
      List<Notice> notices) {
    var dashboard = new RuleDashboardController();
    VersionStore.current().save("discount", dmn.get(), "ann", null);
    dashboard.setSelected(rule(dashboard, "discount"));
    dashboard.showDetails();
    var draft = dashboard.getVersions().get(0);

    dashboard.activate(draft.version());

    assertThat(draft.fieldChanges()).as("listed in the row of the version").isEqualTo(fieldChanges);
    assertThat(dashboard.getNotices()).isEqualTo(notices);
    assertThat(dashboard.getSelected().live()).isEqualTo(live);
    assertThat(dashboard.getVersions()).extracting(VersionRow::version)
        .filteredOn(version -> version.status() == VersionStatus.LIVE)
        .extracting(RuleVersion::version, RuleVersion::activatedBy)
        .containsExactly(tuple(live, live == 1 ? null : Ivy.session().getSessionUserName()));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> activations() {
    var changes = List.of("the decision 'discount' is gone", "the decision 'doubled' is new",
        "the decision 'tripled' is new");
    return Stream.of(
        argumentSet("a version with other rows", OTHER_ROWS, 2, List.of(),
            List.of(Notice.info("Version 2 of discount is live. The processes use it from their next evaluation."))),
        argumentSet("but not a version that changes the fields", OTHER_FIELDS, 1, changes,
            Stream.concat(Stream.of("Version 2 of discount is not activated: it changes the fields that the processes use."),
                changes.stream()).map(Notice::error).toList()));
  }

  @ParameterizedTest
  @MethodSource("rollbacks")
  void rollback_makesTheVersionLiveThatWasLiveBefore(Consumer<VersionStore> before, int live, List<Notice> notices) {
    before.accept(VersionStore.current());
    var dashboard = new RuleDashboardController();
    dashboard.setSelected(rule(dashboard, "discount"));

    dashboard.rollback();

    assertThat(dashboard.getNotices()).isEqualTo(notices);
    assertThat(dashboard.getSelected().live()).isEqualTo(live);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> rollbacks() {
    Consumer<VersionStore> nothing = store -> {};
    Consumer<VersionStore> activatedDraft = store -> {
      store.syncProjectFile("discount", DmnModels.discount());
      store.save("discount", DmnModels.discount().replace("<text>15</text>", "<text>20</text>"), "ann", null);
      store.activate("discount", 2, "ann");
    };
    Consumer<VersionStore> deployedOtherFields = store -> store.syncProjectFile("discount", DmnModels.TWO_DECISIONS);
    return Stream.of(
        argumentSet("after an activation", activatedDraft, 1,
            List.of(Notice.info("Version 1 of discount is live again. The processes use it from their next evaluation."))),
        argumentSet("but tells if no version was live before", nothing, 1,
            List.of(Notice.warn("No version of discount was live before version 1."))),
        argumentSet("but not if that version changes the fields", deployedOtherFields, 2,
            Stream.of("Version 1 of discount is not made live again: it changes the fields that the processes use.",
                "the decision 'discount' is gone", "the decision 'doubled' is new", "the decision 'tripled' is new")
                .map(Notice::error).toList()));
  }

  @Test
  void fileTheDmnEngineCannotRead_isMarkedWithTheReason() {
    var unreadable = rule("unreadable");

    assertThat(unreadable.decisions()).isEmpty();
    assertThat(unreadable.problem()).contains("_input_missing");
  }

  @Test
  void reasonReplacesTheRules_ifTheRuleEngineCannotAnswer() {
    RuleEngine.engine(new DmnEngine() {

      @Override
      public List<DmnMessage> validate(String dmn) {
        return List.of();
      }

      @Override
      public DmnModelInfo describe(String dmn) {
        throw new IllegalStateException("no engine today");
      }

      @Override
      public DmnResult evaluate(String dmn, String decision, Map<String, Object> input) {
        return null;
      }
    });

    var dashboard = new RuleDashboardController();

    assertThat(dashboard.getRules()).isEmpty();
    assertThat(dashboard.getProblem()).isEqualTo("The DMN engine failed: no engine today");
  }

  private static Rule rule(String name) {
    return rule(new RuleDashboardController(), name);
  }

  private static Rule rule(RuleDashboardController dashboard, String name) {
    return dashboard.getRules().stream()
        .filter(rule -> rule.name().equals(name))
        .findFirst()
        .orElseThrow();
  }
}
