package org.ing.filebot.service;

import org.ing.filebot.model.dto.CreateFileRequestDto;
import org.ing.filebot.model.dto.FileInfoDto;

import java.nio.file.Path;
import java.util.List;

public interface WorkspaceService {

    Path getWorkspaceRoot();

    Path getRulesFileRoot();

    List<FileInfoDto> listFiles(String subDir);

    FileInfoDto createFile(CreateFileRequestDto request);

    List<FileInfoDto> seedSampleFiles();

    void deleteFile(String relativePath);

    void clearWorkspace();

    void refreshMetrics();
}
