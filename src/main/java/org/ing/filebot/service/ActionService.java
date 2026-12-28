package org.ing.filebot.service;

import org.ing.filebot.model.dto.ActionDto;

import java.nio.file.Path;

public interface ActionService {

    /**
     * Executes or simulates the given action on a file inside the sandboxed workspace.
     *
     * @return human-readable summary of the performed or planned action
     */
    String executeAction(Path file, ActionDto actionDto, Path workspaceRoot, boolean dryRun);
}
