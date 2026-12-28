package org.ing.filebot.service.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum MatcherRule {

    EXTENSION_IS_NOT("extensionIsNot"),
    EXTENSION_IS("extensionIs"),
    MODIFIED_DATE_GREATER_THEN("modifiedDateGreaterThen"),
    MODIFIED_DATE_LESS_THEN("modifiedDateLessThen"),
    NAME_CONTAINS("nameContains");

    private final String type;

    public static MatcherRule fromType(final String type) {
        return Arrays.stream(values())
                .filter(rule -> rule.type.equals(type))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown matcherRule: '" + type + "'. Allowed values: " +
                                Arrays.stream(values()).map(MatcherRule::getType).toList()));
    }
}
