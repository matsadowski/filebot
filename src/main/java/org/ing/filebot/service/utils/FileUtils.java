package org.ing.filebot.service.utils;

import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class FileUtils {

    private static final Logger log = LoggerFactory.getLogger(FileUtils.class);

    private FileUtils() {
    }

    /**
     * Extracts extension from the file name only (ignoring dots in parent directories).
     */
    public static Optional<String> getExtension(Path path) {
        if (path == null || path.getFileName() == null) {
            return Optional.empty();
        }
        String filename = path.getFileName().toString();
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return Optional.empty();
        }
        return Optional.of(filename.substring(lastDot + 1));
    }

    /**
     * Resolves a relative path safely inside the given root directory, preventing path traversal.
     */
    public static Path resolveInsideRoot(Path rootDir, String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return rootDir.toAbsolutePath().normalize();
        }
        Path candidate = Path.of(relativePath);
        if (candidate.isAbsolute()) {
            throw new InvalidRequestException("Absolute paths are not allowed: '" + relativePath + "'. Use a relative path inside the workspace.");
        }
        Path normalizedRoot = rootDir.toAbsolutePath().normalize();
        Path resolved = normalizedRoot.resolve(candidate).normalize();
        if (!resolved.startsWith(normalizedRoot)) {
            throw new InvalidRequestException("Path escapes allowed sandbox directory: '" + relativePath + "'");
        }
        return resolved;
    }

    public static void createDirectories(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            Files.createDirectories(directory);
        }
    }

    public static void deleteFile(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new ResourceNotFoundException("File not found: " + file.getFileName());
        }
        Files.delete(file);
        log.info("Deleted file: {}", file);
    }

    public static void copyFile(Path source, Path destination) throws IOException {
        createDirectories(destination.getParent());
        Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        log.info("Copied file {} -> {}", source, destination);
    }

    public static void moveFile(Path source, Path destination) throws IOException {
        createDirectories(destination.getParent());
        Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        log.info("Moved file {} -> {}", source, destination);
    }

    public static List<Path> listRegularFiles(Path directory) throws IOException {
        if (!Files.exists(directory) || !Files.isDirectory(directory)) {
            throw new ResourceNotFoundException("Directory not found: " + directory.getFileName());
        }
        try (Stream<Path> stream = Files.list(directory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
        }
    }

    public static List<Path> listRegularFilesRecursively(Path directory) throws IOException {
        if (!Files.exists(directory) || !Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(directory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        }
    }

    public static void clearDirectoryContents(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            Files.createDirectories(directory);
            return;
        }
        try (Stream<Path> stream = Files.walk(directory)) {
            List<Path> toDelete = stream
                    .filter(path -> !path.equals(directory))
                    .sorted(Comparator.reverseOrder())
                    .toList();
            for (Path path : toDelete) {
                Files.deleteIfExists(path);
            }
        }
        log.info("Cleared workspace directory: {}", directory);
    }
}
