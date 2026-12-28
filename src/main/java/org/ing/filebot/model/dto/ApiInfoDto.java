package org.ing.filebot.model.dto;

import java.util.List;

public record ApiInfoDto(
        String application,
        String version,
        String dateFormat,
        String workspaceDir,
        List<String> supportedMatcherRules,
        List<String> supportedActions
) {
}
