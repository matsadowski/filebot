package org.ing.filebot.model.dto;

public record FileActionResultDto(
        String fileName,
        String relativePath,
        boolean matched,
        String matchedScript,
        String actionName,
        String actionParam,
        boolean executed,
        String status,
        String message
) {
}
