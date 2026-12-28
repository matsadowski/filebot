package org.ing.filebot.model.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateFileRequestDto(
        @NotBlank(message = "relativePath must not be blank")
        String relativePath,
        String content,
        /**
         * Optional last-modified date in yyyyMMdd format.
         */
        String lastModified
) {
}
