package org.ing.filebot.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.ing.filebot.config.FilebotProperties;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.ActionDto;
import org.ing.filebot.model.dto.CreateFileRequestDto;
import org.ing.filebot.model.dto.ExecutionResponseDto;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.ing.filebot.model.dto.MatchersDto;
import org.ing.filebot.model.dto.ScriptsDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileBotServiceImplTest {

    @TempDir
    Path tempWorkspace;

    private SimpleMeterRegistry registry;
    private WorkspaceServiceImpl workspaceService;
    private FileBotServiceImpl fileBotService;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        FilebotMetrics metrics = new FilebotMetrics(registry);
        FilebotProperties props = new FilebotProperties();
        props.setWorkspaceDir(tempWorkspace.toString());
        props.setRulesFileDir(".");

        workspaceService = new WorkspaceServiceImpl(props, metrics);
        workspaceService.init();

        fileBotService = new FileBotServiceImpl(
                new JsonServiceImpl(new ObjectMapper()),
                new MatcherRuleServiceImpl(metrics),
                new ActionServiceImpl(metrics),
                workspaceService,
                metrics
        );
    }

    @Test
    void shouldApplyFirstMatchingScriptOnlyAndRespectDryRun() {
        workspaceService.createFile(new CreateFileRequestDto("RAPORT_DRAFT.txt", "draft", "20240101"));
        workspaceService.createFile(new CreateFileRequestDto("RAPORT_FINAL.pdf", "final", "20240101"));

        FilebotRequestDto request = FilebotRequestDto.builder()
                .targetDirectory(".")
                .dryRun(true)
                .scripts(List.of(
                        ScriptsDto.builder()
                                .name("Delete non-PDF reports")
                                .matchers(List.of(
                                        new MatchersDto("nameContains", "RAPORT"),
                                        new MatchersDto("extensionIsNot", "pdf")
                                ))
                                .action(new ActionDto("delete", null))
                                .build(),
                        ScriptsDto.builder()
                                .name("Copy all reports")
                                .matchers(List.of(new MatchersDto("nameContains", "RAPORT")))
                                .action(new ActionDto("copyTo", "reports_copy"))
                                .build()
                ))
                .build();

        ExecutionResponseDto response = fileBotService.execute(request);

        assertThat(response.dryRun()).isTrue();
        assertThat(response.filesScanned()).isEqualTo(2);
        assertThat(response.filesMatched()).isEqualTo(2);
        assertThat(response.actionsExecuted()).isZero();
        assertThat(response.results())
                .anySatisfy(r -> {
                    assertThat(r.fileName()).isEqualTo("RAPORT_DRAFT.txt");
                    assertThat(r.matchedScript()).isEqualTo("Delete non-PDF reports");
                    assertThat(r.status()).isEqualTo("SIMULATED");
                })
                .anySatisfy(r -> {
                    assertThat(r.fileName()).isEqualTo("RAPORT_FINAL.pdf");
                    assertThat(r.matchedScript()).isEqualTo("Copy all reports");
                    assertThat(r.status()).isEqualTo("SIMULATED");
                });
        // Dry-run must leave both files untouched
        assertThat(tempWorkspace.resolve("RAPORT_DRAFT.txt")).exists();
        assertThat(tempWorkspace.resolve("reports_copy")).doesNotExist();
    }

    @Test
    void shouldFailValidationBeforeModifyingAnyFile() {
        workspaceService.createFile(new CreateFileRequestDto("RAPORT_DRAFT.txt", "draft", "20240101"));

        FilebotRequestDto badRequest = FilebotRequestDto.builder()
                .dryRun(false)
                .scripts(List.of(
                        ScriptsDto.builder()
                                .name("Valid script")
                                .matchers(List.of(new MatchersDto("nameContains", "RAPORT")))
                                .action(new ActionDto("delete", null))
                                .build(),
                        ScriptsDto.builder()
                                .name("Invalid script")
                                .matchers(List.of(new MatchersDto("nameContains", "IMG")))
                                .action(new ActionDto("unknownAction", null))
                                .build()
                ))
                .build();

        assertThatThrownBy(() -> fileBotService.execute(badRequest))
                .isInstanceOf(InvalidRequestException.class);
        assertThat(tempWorkspace.resolve("RAPORT_DRAFT.txt")).exists();
    }
}
