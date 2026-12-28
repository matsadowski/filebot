package org.ing.filebot.service.impl;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.ActionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ActionServiceImplTest {

    @TempDir
    Path workspace;

    private Path sampleFile;
    private SimpleMeterRegistry registry;
    private ActionServiceImpl actionService;

    @BeforeEach
    void setUp() throws IOException {
        registry = new SimpleMeterRegistry();
        actionService = new ActionServiceImpl(new FilebotMetrics(registry));
        sampleFile = workspace.resolve("photo.jpg");
        Files.writeString(sampleFile, "img-data");
    }

    @Test
    void shouldSimulateActionsWithoutTouchingFilesInDryRunMode() {
        String msg = actionService.executeAction(sampleFile, new ActionDto("delete", null), workspace, true);
        assertThat(msg).startsWith("DRY_RUN: would delete");
        assertThat(sampleFile).exists();

        double simulatedCount = registry.get("filebot.actions")
                .tag("action", "delete")
                .tag("mode", "dry_run")
                .tag("status", "success")
                .counter()
                .count();
        assertThat(simulatedCount).isEqualTo(1.0);
    }

    @Test
    void shouldCopyMoveAndDeleteInLiveMode() {
        String copyMsg = actionService.executeAction(sampleFile, new ActionDto("copyTo", "backup"), workspace, false);
        assertThat(copyMsg).contains("Copied");
        assertThat(workspace.resolve("backup/photo.jpg")).exists().hasContent("img-data");
        assertThat(sampleFile).exists();

        String moveMsg = actionService.executeAction(sampleFile, new ActionDto("moveTo", "archive/2021"), workspace, false);
        assertThat(moveMsg).contains("Moved");
        assertThat(sampleFile).doesNotExist();
        assertThat(workspace.resolve("archive/2021/photo.jpg")).exists();

        String deleteMsg = actionService.executeAction(workspace.resolve("backup/photo.jpg"), new ActionDto("delete", null), workspace, false);
        assertThat(deleteMsg).contains("Deleted");
        assertThat(workspace.resolve("backup/photo.jpg")).doesNotExist();
    }

    @Test
    void shouldRejectMissingActionParamTraversalAndUnknownAction() {
        assertThatThrownBy(() -> actionService.executeAction(sampleFile, new ActionDto("moveTo", ""), workspace, false))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("actionParam is required");

        assertThatThrownBy(() -> actionService.executeAction(sampleFile, new ActionDto("copyTo", "../../tmp"), workspace, false))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("escapes allowed sandbox");

        assertThatThrownBy(() -> actionService.executeAction(sampleFile, new ActionDto("invalid", null), workspace, false))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Unknown actionName");
    }
}
