package com.vertex.vertex.helper;
import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

public class FindRootFolder {
    public static Path resolveProjectRoot(Path clonedDir, String techStack) throws IOException {
        List<String> markerFiles = getMarkerFiles(techStack);

        // 1. Fast path: user pushed the contents directly to repo root
        for (String marker : markerFiles) {
            if (Files.isRegularFile(clonedDir.resolve(marker))) {
                return clonedDir;
            }
        }

        // 2. Fallback: user pushed the parent folder (e.g., userproject/TestProject)
        Set<String> ignoredDirs = Set.of(".git", "node_modules", "target", "build", ".idea", "venv", "__pycache__");

        try (Stream<Path> paths = Files.walk(clonedDir, 3)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(p -> markerFiles.contains(p.getFileName().toString()))
                    .filter(p -> isNotInsideIgnoredDir(clonedDir.relativize(p), ignoredDirs))
                    // Prefer the shallowest match (avoids picking a nested sub-module or test fixture)
                    .min(Comparator.comparingInt(Path::getNameCount))
                    .map(Path::getParent)
                    .orElseThrow(() -> new IllegalStateException(
                            "Could not find " + markerFiles + " inside cloned repository."
                    ));
        }
    }

    private static List<String> getMarkerFiles(String techStack) {
        if (techStack == null || techStack.isBlank()) {
            throw new IllegalArgumentException("techStack is required");
        }

        return switch (techStack.trim().toUpperCase(Locale.ROOT)) {
            case "DOCKER", "DOCKERFILE" -> List.of("Dockerfile");
            case "SPRING_BOOT_MAVEN" -> List.of("pom.xml");
            case "SPRING_BOOT_GRADLE" -> List.of("build.gradle", "build.gradle.kts");
            case "NODE", "EXPRESS", "NODE_EXPRESS", "REACT", "STATIC_VITE_REACT" -> List.of("package.json");
            case "DJANGO", "PYTHON_DJANGO" -> List.of("manage.py");
            case "FLASK", "FASTAPI", "PYTHON_FLASK", "PYTHON_FASTAPI" -> List.of("requirements.txt", "pyproject.toml");
            default -> throw new IllegalArgumentException("Unsupported techStack: " + techStack);
        };
    }




    private static boolean isNotInsideIgnoredDir(Path relativePath, Set<String> ignoredDirs) {
        for (Path part : relativePath) {
            if (ignoredDirs.contains(part.toString())) {
                return false;
            }
        }
        return true;
    }

}
