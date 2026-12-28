package org.ing.filebot.service.impl;

import jakarta.annotation.PostConstruct;
import org.ing.filebot.config.FilebotProperties;
import org.ing.filebot.exception.FilebotException;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.CreateFileRequestDto;
import org.ing.filebot.model.dto.FileInfoDto;
import org.ing.filebot.service.MatcherRuleService;
import org.ing.filebot.service.WorkspaceService;
import org.ing.filebot.service.utils.FileUtils;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class WorkspaceServiceImpl implements WorkspaceService {

    private final Path workspaceRoot;
    private final Path rulesFileRoot;
    private final FilebotMetrics metrics;

    public WorkspaceServiceImpl(FilebotProperties properties, FilebotMetrics metrics) {
        this.workspaceRoot = Path.of(properties.getWorkspaceDir()).toAbsolutePath().normalize();
        this.rulesFileRoot = Path.of(properties.getRulesFileDir()).toAbsolutePath().normalize();
        this.metrics = metrics;
    }

    @PostConstruct
    void init() {
        try {
            FileUtils.createDirectories(workspaceRoot);
            refreshMetrics();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize FileBot workspace directory: " + workspaceRoot, ex);
        }
    }

    @Override
    public Path getWorkspaceRoot() {
        return workspaceRoot;
    }

    @Override
    public Path getRulesFileRoot() {
        return rulesFileRoot;
    }

    @Override
    public List<FileInfoDto> listFiles(String subDir) {
        Path dir = FileUtils.resolveInsideRoot(workspaceRoot, subDir);
        try {
            return FileUtils.listRegularFiles(dir).stream()
                    .map(this::toFileInfo)
                    .toList();
        } catch (IOException ex) {
            throw new FilebotException("Failed to list files in directory: " + subDir, ex);
        }
    }

    @Override
    public FileInfoDto createFile(CreateFileRequestDto request) {
        Path target = FileUtils.resolveInsideRoot(workspaceRoot, request.relativePath());
        if (target.equals(workspaceRoot)) {
            throw new InvalidRequestException("relativePath must point to a file inside the workspace");
        }
        try {
            FileUtils.createDirectories(target.getParent());
            String content = request.content() != null ? request.content() : "";
            Files.writeString(target, content, StandardCharsets.UTF_8);

            if (request.lastModified() != null && !request.lastModified().isBlank()) {
                LocalDate parsedDate = parseDate(request.lastModified());
                Files.setLastModifiedTime(target, FileTime.from(parsedDate.atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            refreshMetrics();
            return toFileInfo(target);
        } catch (IOException ex) {
            throw new FilebotException("Failed to create file: " + request.relativePath(), ex);
        }
    }

    @Override
    public List<FileInfoDto> seedSampleFiles() {
        return List.of(
                createFile(new CreateFileRequestDto("RAPORT_Q1.txt", "Temporary draft report to be deleted", "20240201")),
                createFile(new CreateFileRequestDto("RAPORT_FINAL.pdf", "Final PDF report to keep", "20240515")),
                createFile(new CreateFileRequestDto("IMG_VACATION_2021.jpg", "Fake image bytes for testing", "20210720")),
                createFile(new CreateFileRequestDto("IMG_RECENT_2025.jpg", "Recent image bytes for testing", "20250310")),
                createFile(new CreateFileRequestDto("notes.md", "Regular markdown notes", "20260110"))
        );
    }

    @Override
    public void deleteFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new InvalidRequestException("path query parameter must not be blank");
        }
        Path target = FileUtils.resolveInsideRoot(workspaceRoot, relativePath);
        if (target.equals(workspaceRoot)) {
            throw new InvalidRequestException("Cannot delete workspace root directory; use all=true to clear contents");
        }
        try {
            FileUtils.deleteFile(target);
            refreshMetrics();
        } catch (IOException ex) {
            throw new FilebotException("Failed to delete file: " + relativePath, ex);
        }
    }

    @Override
    public void clearWorkspace() {
        try {
            FileUtils.clearDirectoryContents(workspaceRoot);
            refreshMetrics();
        } catch (IOException ex) {
            throw new FilebotException("Failed to clear workspace directory", ex);
        }
    }

    @Override
    public void refreshMetrics() {
        try {
            List<Path> files = FileUtils.listRegularFilesRecursively(workspaceRoot);
            long totalBytes = 0;
            for (Path file : files) {
                totalBytes += Files.size(file);
            }
            metrics.updateWorkspaceStats(files.size(), totalBytes);
        } catch (IOException ex) {
            // Keep service running even if transient metric scan fails
        }
    }

    private FileInfoDto toFileInfo(Path path) {
        try {
            return new FileInfoDto(
                    path.getFileName().toString(),
                    workspaceRoot.relativize(path).toString(),
                    FileUtils.getExtension(path).orElse(""),
                    Files.size(path),
                    Files.getLastModifiedTime(path).toInstant()
            );
        } catch (IOException ex) {
            throw new FilebotException("Failed to inspect file: " + path.getFileName(), ex);
        }
    }

    private LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date, MatcherRuleService.DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new InvalidRequestException(
                    "Invalid lastModified date '" + date + "'. Expected format: " + MatcherRuleService.DATE_PATTERN, ex);
        }
    }
}
