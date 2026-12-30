package com.axonivy.utils.dmn.rule.engine.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.kie.dmn.feel.lang.types.BuiltInType;

import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.core.DmnModelInfo.Decision;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

class TestFieldChanges {

  private static final MappedType NUMBER = new MappedType.Value(BuiltInType.NUMBER);
  private static final MappedType STRING = new MappedType.Value(BuiltInType.STRING);
  private static final Map<String, MappedType> INPUTS = Map.of("amount", NUMBER, "tier", STRING);
  private static final Decision DISCOUNT = new Decision(INPUTS, NUMBER);
  private static final Decision LABEL = new Decision(Map.of("tier", STRING), STRING);
  private static final DmnModelInfo PROJECT = new DmnModelInfo(INPUTS, Map.of("discount", DISCOUNT, "label", LABEL));

  @ParameterizedTest
  @MethodSource("versions")
  void between_saysWhatAVersionChanges(DmnModelInfo version, List<String> changes) {
    assertThat(FieldChanges.between(PROJECT, version)).isEqualTo(changes);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> versions() {
    var withCountry = Map.of("amount", NUMBER, "tier", STRING, "country", STRING);
    return Stream.of(
        argumentSet("nothing, with the same fields", new DmnModelInfo(INPUTS, Map.of("label", LABEL, "discount", DISCOUNT)),
            List.of()),
        argumentSet("a new decision and one less", new DmnModelInfo(INPUTS, Map.of("discount", DISCOUNT, "bonus", LABEL)),
            List.of("the decision 'label' is gone", "the decision 'bonus' is new")),
        argumentSet("the inputs of a decision",
            version(withCountry, new Decision(Map.of("amount", STRING, "country", STRING), NUMBER)),
            List.of("the input 'amount' of the decision 'discount' changes from number to string",
                "the decision 'discount' no longer has the input 'tier'",
                "the decision 'discount' has the new input 'country'")),
        argumentSet("the result of a decision", version(INPUTS, new Decision(INPUTS, STRING)),
            List.of("the result of the decision 'discount' changes from number to string")),
        argumentSet("a new input of the model that no decision needs", version(withCountry, DISCOUNT),
            List.of("the model has the new input 'country', which no decision needs")));
  }

  private static DmnModelInfo version(Map<String, MappedType> inputs, Decision discount) {
    return new DmnModelInfo(inputs, Map.of("discount", discount, "label", LABEL));
  }
}
