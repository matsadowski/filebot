package org.ing.filebot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.ing.filebot.model.dto.ApiInfoDto;
import org.ing.filebot.model.dto.ExecuteFromFileRequestDto;
import org.ing.filebot.model.dto.ExecutionResponseDto;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.ing.filebot.service.FileBotService;
import org.ing.filebot.service.JsonService;
import org.ing.filebot.service.MatcherRuleService;
import org.ing.filebot.service.WorkspaceService;
import org.ing.filebot.service.constant.ActionName;
import org.ing.filebot.service.constant.MatcherRule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "FileBot Rules", description = "Execute rule-based file automation and inspect supported rules")
public class FileBotController {

    private final FileBotService fileBotService;
    private final JsonService jsonService;
    private final WorkspaceService workspaceService;
    private final String appName;
    private final String appVersion;

    public FileBotController(
            FileBotService fileBotService,
            JsonService jsonService,
            WorkspaceService workspaceService,
            @Value("${info.app.name:FileBot REST Service}") String appName,
            @Value("${info.app.version:2.0.0-SNAPSHOT}") String appVersion) {
        this.fileBotService = fileBotService;
        this.jsonService = jsonService;
        this.workspaceService = workspaceService;
        this.appName = appName;
        this.appVersion = appVersion;
    }

    @GetMapping("/info")
    @Operation(summary = "Get FileBot API metadata, supported matcher rules, and supported actions")
    public ApiInfoDto info() {
        return new ApiInfoDto(
                appName,
                appVersion,
                MatcherRuleService.DATE_PATTERN,
                workspaceService.getWorkspaceRoot().toString(),
                Arrays.stream(MatcherRule.values()).map(MatcherRule::getType).toList(),
                Arrays.stream(ActionName.values()).map(ActionName::getType).toList()
        );
    }

    @GetMapping("/filebot/rules/default")
    @Operation(summary = "Get default sample rule configuration JSON")
    public FilebotRequestDto defaultRules() {
        return jsonService.loadDefaultRules();
    }

    @PostMapping("/filebot/execute")
    @Operation(summary = "Execute or simulate (dryRun=true) FileBot rules against the sandboxed workspace")
    public ExecutionResponseDto execute(@Valid @RequestBody FilebotRequestDto request) {
        return fileBotService.execute(request);
    }

    @PostMapping("/filebot/execute-from-file")
    @Operation(summary = "Load FileBot rules from a JSON file and execute or simulate them")
    public ExecutionResponseDto executeFromFile(@Valid @RequestBody ExecuteFromFileRequestDto request) {
        return fileBotService.executeFromFile(request);
    }
}
