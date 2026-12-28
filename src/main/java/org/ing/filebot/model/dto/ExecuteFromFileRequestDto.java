package org.ing.filebot.model.dto;

import jakarta.validation.constraints.NotBlank;

public record ExecuteFromFileRequestDto(
        @NotBlank(message = "rulesFilePath must not be blank")
        String rulesFilePath,
        String targetDirectory,
        Boolean dryRun
) {
}
