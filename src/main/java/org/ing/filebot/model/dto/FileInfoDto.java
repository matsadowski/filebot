package org.ing.filebot.model.dto;

import java.time.Instant;

public record FileInfoDto(
        String name,
        String relativePath,
        String extension,
        long sizeBytes,
        Instant lastModified
) {
}
