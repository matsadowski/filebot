package org.ing.filebot.service.impl;

import org.ing.filebot.exception.FilebotException;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.ActionDto;
import org.ing.filebot.service.ActionService;
import org.ing.filebot.service.constant.ActionName;
import org.ing.filebot.service.utils.FileUtils;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

@Service
public class ActionServiceImpl implements ActionService {

    private final FilebotMetrics metrics;

    public ActionServiceImpl(FilebotMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public String executeAction(Path file, ActionDto actionDto, Path workspaceRoot, boolean dryRun) {
        ActionName actionName;
        try {
            actionName = ActionName.fromType(actionDto.getActionName());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(ex.getMessage(), ex);
        }

        try {
            String message = switch (actionName) {
                case DELETE -> {
                    if (dryRun) {
                        yield "DRY_RUN: would delete " + workspaceRoot.relativize(file);
                    }
                    FileUtils.deleteFile(file);
                    yield "Deleted " + workspaceRoot.relativize(file);
                }
                case COPY_TO -> {
                    Path destinationDir = requireDestinationDir(workspaceRoot, actionDto.getActionParam(), actionName);
                    Path destination = destinationDir.resolve(file.getFileName());
                    if (dryRun) {
                        yield "DRY_RUN: would copy " + workspaceRoot.relativize(file) + " -> " + workspaceRoot.relativize(destination);
                    }
                    FileUtils.copyFile(file, destination);
                    yield "Copied " + workspaceRoot.relativize(file) + " -> " + workspaceRoot.relativize(destination);
                }
                case MOVE_TO -> {
                    Path destinationDir = requireDestinationDir(workspaceRoot, actionDto.getActionParam(), actionName);
                    Path destination = destinationDir.resolve(file.getFileName());
                    if (dryRun) {
                        yield "DRY_RUN: would move " + workspaceRoot.relativize(file) + " -> " + workspaceRoot.relativize(destination);
                    }
                    FileUtils.moveFile(file, destination);
                    yield "Moved " + workspaceRoot.relativize(file) + " -> " + workspaceRoot.relativize(destination);
                }
            };

            metrics.recordAction(actionName.getType(), dryRun, true);
            return message;
        } catch (InvalidRequestException ex) {
            metrics.recordAction(actionName.getType(), dryRun, false);
            throw ex;
        } catch (IOException ex) {
            metrics.recordAction(actionName.getType(), dryRun, false);
            throw new FilebotException("Failed to execute action '" + actionName.getType() + "' on file " + file.getFileName(), ex);
        }
    }

    private Path requireDestinationDir(Path workspaceRoot, String actionParam, ActionName actionName) {
        if (actionParam == null || actionParam.isBlank()) {
            throw new InvalidRequestException("actionParam is required for action '" + actionName.getType() + "'");
        }
        return FileUtils.resolveInsideRoot(workspaceRoot, actionParam);
    }
}
