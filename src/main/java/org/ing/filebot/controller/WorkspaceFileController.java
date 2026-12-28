package org.ing.filebot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.ing.filebot.model.dto.CreateFileRequestDto;
import org.ing.filebot.model.dto.FileInfoDto;
import org.ing.filebot.service.WorkspaceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Workspace Files", description = "Manage files inside the sandboxed FileBot workspace for testing")
public class WorkspaceFileController {

    private final WorkspaceService workspaceService;

    public WorkspaceFileController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping
    @Operation(summary = "List regular files inside the sandboxed workspace or a subdirectory")
    public List<FileInfoDto> listFiles(@RequestParam(required = false, defaultValue = ".") String subDir) {
        return workspaceService.listFiles(subDir);
    }

    @PostMapping
    @Operation(summary = "Create or overwrite a file in the sandboxed workspace")
    public ResponseEntity<FileInfoDto> createFile(@Valid @RequestBody CreateFileRequestDto request) {
        FileInfoDto created = workspaceService.createFile(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/seed")
    @Operation(summary = "Populate the sandboxed workspace with sample files for quick Postman testing")
    public ResponseEntity<List<FileInfoDto>> seedSampleFiles() {
        return ResponseEntity.status(HttpStatus.CREATED).body(workspaceService.seedSampleFiles());
    }

    @DeleteMapping
    @Operation(summary = "Delete a single file (path=...) or clear the entire workspace (all=true)")
    public Map<String, Object> deleteFiles(
            @RequestParam(required = false) String path,
            @RequestParam(required = false, defaultValue = "false") boolean all) {
        if (all) {
            workspaceService.clearWorkspace();
            return Map.of("status", "cleared");
        }
        workspaceService.deleteFile(path);
        return Map.of("status", "deleted", "path", path);
    }
}
