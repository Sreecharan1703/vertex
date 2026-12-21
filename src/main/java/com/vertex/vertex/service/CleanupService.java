package com.vertex.vertex.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

@Service
public class CleanupService {
    public void resetFolder(Path folder) throws IOException {
        Path normalized = folder.toAbsolutePath().normalize();
        if (Files.exists(normalized)) {
            try (var walk = Files.walk(normalized)) {
                walk.sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            path.toFile().setWritable(true);
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            }
                        });
            } catch (UncheckedIOException e) {
                throw e.getCause();
            }
        }
        Files.createDirectories(normalized);
    }
}
