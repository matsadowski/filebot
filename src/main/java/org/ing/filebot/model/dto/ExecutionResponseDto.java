package org.ing.filebot.model.dto;

import java.time.Instant;
import java.util.List;

public record ExecutionResponseDto(
        Instant executedAt,
        String targetDirectory,
        boolean dryRun,
        int filesScanned,
        int filesMatched,
        int filesUnmatched,
        int actionsExecuted,
        long durationMs,
        List<FileActionResultDto> results
) {
}
