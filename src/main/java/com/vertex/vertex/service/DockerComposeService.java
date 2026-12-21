package com.vertex.vertex.service;

import com.vertex.vertex.dto.CommandResult;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class DockerComposeService {
    public List<Path> findComposeFile(Path root, int maxDepth) throws IOException {
        Set<String> ignoredDirs = Set.of(
                ".git", "node_modules", "target", "build", "dist", ".venv", "venv", "__pycache__"
        );
        Set<String> composeNames = Set.of(
                "compose.yaml", "compose.yml", "docker-compose.yaml", "docker-compose.yml"
        );

        Path normalizedRoot = root.toAbsolutePath().normalize();
        if (Files.notExists(normalizedRoot)) {
            return List.of();
        }

        try (var stream = Files.find(normalizedRoot, maxDepth, (path, attrs) ->
                attrs.isRegularFile() && composeNames.contains(path.getFileName().toString())
        )) {
            return stream
                    .filter(path -> {
                        Path rel = normalizedRoot.relativize(path);
                        for (Path part : rel) {
                            if (ignoredDirs.contains(part.toString())) {
                                return false;
                            }
                        }
                        return true;
                    })
                    .map(normalizedRoot::relativize)
                    .sorted(Comparator.comparingInt(Path::getNameCount).thenComparing(Path::toString))
                    .toList();
        }
    }

    public Path selectComposeFile(Path root, List<Path> found) {
        if (found.isEmpty()) {
            throw new IllegalStateException("No compose file found");
        }
        if (found.size() == 1) {
            return root.resolve(found.get(0)).normalize();
        }

        List<Path> rootMatches = found.stream()
                .filter(p -> p.getNameCount() == 1)
                .toList();

        if (rootMatches.size() == 1) {
            return root.resolve(rootMatches.get(0)).normalize();
        }

        throw new IllegalArgumentException(
                "Multiple compose files found; specify one explicitly: " + found
        );
    }


    public CommandResult runCompose(
            Path projectDir,
            Path composeFile,
            String projectName,
            Map<String, String> envVars,
            Duration timeout,
            String... composeArgs
    ) throws IOException, InterruptedException {

        List<String> cmd = new ArrayList<>();
        cmd.add("docker");
        cmd.add("compose");
        cmd.add("-p");
        cmd.add(projectName);
        cmd.add("-f");
        cmd.add(composeFile.toAbsolutePath().normalize().toString());
        cmd.addAll(List.of(composeArgs));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(projectDir.toAbsolutePath().normalize().toFile());
        pb.redirectErrorStream(true);

        // Inject env vars for ${VAR} interpolation inside compose.yaml
        if (envVars != null && !envVars.isEmpty()) {
            pb.environment().putAll(envVars);
        }

        Process process = pb.start();
        String output;
        try (var reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n"));
        }

        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            return new CommandResult(-1, output + "\n[TIMEOUT] docker compose exceeded " + timeout);
        }

        return new CommandResult(process.exitValue(), output);
    }
}
