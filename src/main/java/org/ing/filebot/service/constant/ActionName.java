package org.ing.filebot.service.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum ActionName {

    DELETE("delete"),
    MOVE_TO("moveTo"),
    COPY_TO("copyTo");

    private final String type;

    public static ActionName fromType(final String type) {
        return Arrays.stream(values())
                .filter(action -> action.type.equals(type))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown actionName: '" + type + "'. Allowed values: " +
                                Arrays.stream(values()).map(ActionName::getType).toList()));
    }
}
