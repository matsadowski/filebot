package org.ing.filebot.service.utils;

import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileUtilsTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldExtractExtensionFromFileNameOnly() {
        assertThat(FileUtils.getExtension(Path.of("report.pdf"))).contains("pdf");
        assertThat(FileUtils.getExtension(Path.of("dir.with.dots/no_extension"))).isEmpty();
        assertThat(FileUtils.getExtension(Path.of("archive.tar.gz"))).contains("gz");
        assertThat(FileUtils.getExtension(Path.of("trailingdot."))).isEmpty();
    }

    @Test
    void shouldAllowPathsInsideSandboxAndRejectTraversalOrAbsolute() {
        Path resolved = FileUtils.resolveInsideRoot(tempDir, "nested/file.txt");
        assertThat(resolved).isEqualTo(tempDir.toAbsolutePath().normalize().resolve("nested/file.txt"));

        assertThatThrownBy(() -> FileUtils.resolveInsideRoot(tempDir, "../outside.txt"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("escapes allowed sandbox");

        assertThatThrownBy(() -> FileUtils.resolveInsideRoot(tempDir, "/etc/passwd"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Absolute paths");
    }

    @Test
    void shouldCopyMoveAndDeleteFiles() throws IOException {
        Path source = tempDir.resolve("sample.txt");
        Files.writeString(source, "hello");

        Path copied = tempDir.resolve("a/b/sample.txt");
        FileUtils.copyFile(source, copied);
        assertThat(copied).exists().hasContent("hello");

        Path moved = tempDir.resolve("archive/sample.txt");
        FileUtils.moveFile(copied, moved);
        assertThat(copied).doesNotExist();
        assertThat(moved).exists().hasContent("hello");

        FileUtils.deleteFile(moved);
        assertThat(moved).doesNotExist();
    }

    @Test
    void shouldListOnlyRegularFilesAndFailForMissingDirectory() throws IOException {
        Files.writeString(tempDir.resolve("b.txt"), "b");
        Files.writeString(tempDir.resolve("a.txt"), "a");
        Files.createDirectories(tempDir.resolve("subdir"));

        assertThat(FileUtils.listRegularFiles(tempDir))
                .extracting(p -> p.getFileName().toString())
                .containsExactly("a.txt", "b.txt");

        assertThatThrownBy(() -> FileUtils.listRegularFiles(tempDir.resolve("missing")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldClearDirectoryContentsWithoutDeletingRoot() throws IOException {
        Files.writeString(tempDir.resolve("top.txt"), "1");
        Path nested = tempDir.resolve("nested/deep.txt");
        FileUtils.createDirectories(nested.getParent());
        Files.writeString(nested, "2");

        FileUtils.clearDirectoryContents(tempDir);

        assertThat(tempDir).exists();
        assertThat(FileUtils.listRegularFilesRecursively(tempDir)).isEmpty();
    }
}
