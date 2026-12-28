package org.ing.filebot.service.impl;

import org.ing.filebot.exception.FilebotException;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.ExecuteFromFileRequestDto;
import org.ing.filebot.model.dto.ExecutionResponseDto;
import org.ing.filebot.model.dto.FileActionResultDto;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.ing.filebot.model.dto.MatchersDto;
import org.ing.filebot.model.dto.ScriptsDto;
import org.ing.filebot.service.ActionService;
import org.ing.filebot.service.FileBotService;
import org.ing.filebot.service.JsonService;
import org.ing.filebot.service.MatcherRuleService;
import org.ing.filebot.service.WorkspaceService;
import org.ing.filebot.service.constant.ActionName;
import org.ing.filebot.service.constant.MatcherRule;
import org.ing.filebot.service.utils.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class FileBotServiceImpl implements FileBotService {

    private static final Logger log = LoggerFactory.getLogger(FileBotServiceImpl.class);

    private final JsonService jsonService;
    private final MatcherRuleService matcherRuleService;
    private final ActionService actionService;
    private final WorkspaceService workspaceService;
    private final FilebotMetrics metrics;

    public FileBotServiceImpl(
            JsonService jsonService,
            MatcherRuleService matcherRuleService,
            ActionService actionService,
            WorkspaceService workspaceService,
            FilebotMetrics metrics) {
        this.jsonService = jsonService;
        this.matcherRuleService = matcherRuleService;
        this.actionService = actionService;
        this.workspaceService = workspaceService;
        this.metrics = metrics;
    }

    @Override
    public ExecutionResponseDto execute(FilebotRequestDto request) {
        long startNanos = System.nanoTime();
        boolean dryRun = request.isDryRun();
        String targetDir = (request.getTargetDirectory() == null || request.getTargetDirectory().isBlank())
                ? "."
                : request.getTargetDirectory();

        boolean success = false;
        try {
            validateRequestSemantics(request);

            Path workspaceRoot = workspaceService.getWorkspaceRoot();
            Path directory = FileUtils.resolveInsideRoot(workspaceRoot, targetDir);
            List<Path> files = FileUtils.listRegularFiles(directory);

            List<FileActionResultDto> results = new ArrayList<>();
            int matchedCount = 0;
            int unmatchedCount = 0;
            int actionsExecuted = 0;

            for (Path file : files) {
                FileActionResultDto fileResult = processSingleFile(file, request.getScripts(), workspaceRoot, dryRun);
                results.add(fileResult);
                if (fileResult.matched()) {
                    matchedCount++;
                    if (fileResult.executed()) {
                        actionsExecuted++;
                    }
                } else {
                    unmatchedCount++;
                    metrics.recordFileUnmatched();
                }
            }

            metrics.recordFilesScanned(files.size());
            workspaceService.refreshMetrics();
            success = true;

            long durationMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
            log.info("FileBot execution completed: targetDirectory='{}', dryRun={}, scanned={}, matched={}, executed={}, durationMs={}",
                    targetDir, dryRun, files.size(), matchedCount, actionsExecuted, durationMs);

            return new ExecutionResponseDto(
                    Instant.now(),
                    targetDir,
                    dryRun,
                    files.size(),
                    matchedCount,
                    unmatchedCount,
                    actionsExecuted,
                    durationMs,
                    results
            );
        } catch (IOException ex) {
            throw new FilebotException("Failed to read files from directory: " + targetDir, ex);
        } finally {
            metrics.recordExecution(dryRun, success, Duration.ofNanos(System.nanoTime() - startNanos));
        }
    }

    @Override
    public ExecutionResponseDto executeFromFile(ExecuteFromFileRequestDto request) {
        Path rulesPath = FileUtils.resolveInsideRoot(workspaceService.getRulesFileRoot(), request.rulesFilePath());
        FilebotRequestDto parsed = jsonService.parseFile(rulesPath);
        if (request.targetDirectory() != null && !request.targetDirectory().isBlank()) {
            parsed.setTargetDirectory(request.targetDirectory());
        }
        if (request.dryRun() != null) {
            parsed.setDryRun(request.dryRun());
        }
        return execute(parsed);
    }

    private FileActionResultDto processSingleFile(Path file, List<ScriptsDto> scripts, Path workspaceRoot, boolean dryRun) {
        String fileName = file.getFileName().toString();
        String relativePath = workspaceRoot.relativize(file).toString();

        for (ScriptsDto script : scripts) {
            boolean allMatched = true;
            for (MatchersDto matcher : script.getMatchers()) {
                if (!matcherRuleService.match(file, matcher)) {
                    allMatched = false;
                }
            }

            if (allMatched) {
                metrics.recordFileMatched(script.getName(), script.getAction().getActionName());
                String message = actionService.executeAction(file, script.getAction(), workspaceRoot, dryRun);
                return new FileActionResultDto(
                        fileName,
                        relativePath,
                        true,
                        script.getName(),
                        script.getAction().getActionName(),
                        script.getAction().getActionParam(),
                        !dryRun,
                        dryRun ? "SIMULATED" : "EXECUTED",
                        message
                );
            }
        }

        return new FileActionResultDto(
                fileName,
                relativePath,
                false,
                null,
                null,
                null,
                false,
                "NO_MATCH",
                "No script matched this file"
        );
    }

    private void validateRequestSemantics(FilebotRequestDto request) {
        if (request.getScripts() == null || request.getScripts().isEmpty()) {
            throw new InvalidRequestException("scripts must not be empty");
        }
        Path workspaceRoot = workspaceService.getWorkspaceRoot();
        for (ScriptsDto script : request.getScripts()) {
            if (script.getMatchers() == null || script.getMatchers().isEmpty()) {
                throw new InvalidRequestException("Script '" + script.getName() + "' must define at least one matcher");
            }
            for (MatchersDto matcher : script.getMatchers()) {
                try {
                    MatcherRule.fromType(matcher.getMatcherRule());
                } catch (IllegalArgumentException ex) {
                    throw new InvalidRequestException(ex.getMessage(), ex);
                }
            }
            if (script.getAction() == null) {
                throw new InvalidRequestException("Script '" + script.getName() + "' must define an action");
            }
            ActionName actionName;
            try {
                actionName = ActionName.fromType(script.getAction().getActionName());
            } catch (IllegalArgumentException ex) {
                throw new InvalidRequestException(ex.getMessage(), ex);
            }
            if (actionName == ActionName.COPY_TO || actionName == ActionName.MOVE_TO) {
                String param = script.getAction().getActionParam();
                if (param == null || param.isBlank()) {
                    throw new InvalidRequestException("actionParam is required for action '" + actionName.getType() + "'");
                }
                FileUtils.resolveInsideRoot(workspaceRoot, param);
            }
        }
    }
}
