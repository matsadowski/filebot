package org.ing.filebot.service.constant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActionAndMatcherEnumTest {

    @ParameterizedTest
    @CsvSource({
            "delete, DELETE",
            "moveTo, MOVE_TO",
            "copyTo, COPY_TO"
    })
    void shouldParseValidActionNames(String type, ActionName expected) {
        assertThat(ActionName.fromType(type)).isEqualTo(expected);
    }

    @Test
    void shouldRejectUnknownActionNameInsteadOfDefaultingToDelete() {
        assertThatThrownBy(() -> ActionName.fromType("wipeEverything"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown actionName");
    }

    @ParameterizedTest
    @CsvSource({
            "extensionIs, EXTENSION_IS",
            "extensionIsNot, EXTENSION_IS_NOT",
            "nameContains, NAME_CONTAINS",
            "modifiedDateGreaterThen, MODIFIED_DATE_GREATER_THEN",
            "modifiedDateLessThen, MODIFIED_DATE_LESS_THEN"
    })
    void shouldParseValidMatcherRules(String type, MatcherRule expected) {
        assertThat(MatcherRule.fromType(type)).isEqualTo(expected);
    }

    @Test
    void shouldRejectUnknownMatcherRule() {
        assertThatThrownBy(() -> MatcherRule.fromType("regexUnknown"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown matcherRule");
    }
}
