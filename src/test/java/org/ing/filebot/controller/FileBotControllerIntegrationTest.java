package org.ing.filebot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.ing.filebot.model.dto.ActionDto;
import org.ing.filebot.model.dto.CreateFileRequestDto;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.ing.filebot.model.dto.MatchersDto;
import org.ing.filebot.model.dto.ScriptsDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability
class FileBotControllerIntegrationTest {

    private static Path sharedTempWorkspace;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) throws Exception {
        sharedTempWorkspace = Files.createTempDirectory("filebot-it-");
        registry.add("filebot.workspace-dir", () -> sharedTempWorkspace.toString());
        registry.add("filebot.rules-file-dir", () -> ".");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetWorkspace() throws Exception {
        mockMvc.perform(delete("/api/v1/files").param("all", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldExposeApiInfoAndDefaultRules() throws Exception {
        mockMvc.perform(get("/api/v1/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dateFormat").value("yyyyMMdd"))
                .andExpect(jsonPath("$.supportedMatcherRules", hasSize(5)))
                .andExpect(jsonPath("$.supportedActions", hasSize(3)));

        mockMvc.perform(get("/api/v1/filebot/rules/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scripts", hasSize(2)));
    }

    @Test
    void shouldSeedCreateListAndExecuteRulesEndToEnd() throws Exception {
        mockMvc.perform(post("/api/v1/files/seed"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(5)));

        CreateFileRequestDto customFile = new CreateFileRequestDto("IMG_CUSTOM_2021.jpg", "pic", "20210505");
        mockMvc.perform(post("/api/v1/files")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customFile)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("IMG_CUSTOM_2021.jpg"))
                .andExpect(jsonPath("$.extension").value("jpg"));

        // Dry-run default rules: RAPORT_Q1.txt would delete, IMG_VACATION_2021.jpg & IMG_CUSTOM_2021.jpg would move
        FilebotRequestDto liveMoveAndDelete = FilebotRequestDto.builder()
                .targetDirectory(".")
                .dryRun(false)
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
                                .name("Move old photos")
                                .matchers(List.of(
                                        new MatchersDto("nameContains", "IMG"),
                                        new MatchersDto("modifiedDateLessThen", "20221231"),
                                        new MatchersDto("modifiedDateGreaterThen", "20200101")
                                ))
                                .action(new ActionDto("moveTo", "archive_2021"))
                                .build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/filebot/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(liveMoveAndDelete)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filesScanned").value(6))
                .andExpect(jsonPath("$.filesMatched").value(3))
                .andExpect(jsonPath("$.actionsExecuted").value(3));

        mockMvc.perform(get("/api/v1/files").param("subDir", "archive_2021"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/files"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void shouldReturnProperValidationAndNotFoundErrors() throws Exception {
        mockMvc.perform(post("/api/v1/filebot/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scripts\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.scripts").exists());

        FilebotRequestDto traversal = FilebotRequestDto.builder()
                .targetDirectory("../../etc")
                .scripts(List.of(
                        ScriptsDto.builder()
                                .name("Bad path")
                                .matchers(List.of(new MatchersDto("nameContains", "passwd")))
                                .action(new ActionDto("delete", null))
                                .build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/filebot/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(traversal)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("sandbox")));

        mockMvc.perform(get("/api/v1/files").param("subDir", "nonexistent_dir"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldExposeHealthAndPrometheusMetrics() throws Exception {
        mockMvc.perform(post("/api/v1/files/seed")).andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/filebot/execute-from-file")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rulesFilePath\":\"src/test/resources/data/valid-rules.json\",\"dryRun\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dryRun").value(true));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("filebot_executions_total")))
                .andExpect(content().string(containsString("filebot_files_scanned_total")))
                .andExpect(content().string(containsString("filebot_workspace_files_count")));
    }
}
