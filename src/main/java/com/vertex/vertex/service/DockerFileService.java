package com.vertex.vertex.service;

import com.vertex.vertex.dto.CommandResult;
import com.vertex.vertex.dto.LiveContainerDeployment;
import com.vertex.vertex.entity.UserProjects;
import com.vertex.vertex.factory.DockerfileFactory;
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
public class DockerFileService {
    public void makeDockerFile(UserProjects userProjects, Path targetDir) throws IOException {
        String techStack =  userProjects.getTechStack();
        Path generatedDockerfile = targetDir.resolve(".vertex.Dockerfile");

        Files.writeString(
                generatedDockerfile,
                DockerfileFactory.forStack(techStack),
                StandardCharsets.UTF_8
        );
    }

    public List<Path> findDockerfiles(Path root, int maxDepth) throws IOException {
        Set<String> ignoredDirs = Set.of(
                ".git", "node_modules", "target", "build", "dist", ".venv", "venv", "__pycache__"
        );

        try (var stream = Files.find(root, maxDepth, (path, attrs) -> {
            if (!attrs.isRegularFile()) return false;
            String name = path.getFileName().toString();
            return name.equals("Dockerfile") || name.equals("docker-compose.yml") || name.equals("compose.yaml");
        })) {
            return stream
                    .filter(path -> {
                        for (Path part : root.relativize(path)) {
                            if (ignoredDirs.contains(part.toString())) return false;
                        }
                        return true;
                    })
                    .map(path -> root.relativize(path))
                    .toList();
        }
    }


    public CommandResult buildImage(
            Path contextDir,
            Path dockerfileAbs,
            String imageTag,
            Duration timeout
    ) throws IOException, InterruptedException {

        Path normalizedContext = contextDir.toAbsolutePath().normalize();
        Path normalizedDockerfile = dockerfileAbs.toAbsolutePath().normalize();

        ProcessBuilder pb = new ProcessBuilder(
                "docker", "build",
                "-t", imageTag,
                "-f", normalizedDockerfile.toString(),
                normalizedContext.toString()
        );
        pb.directory(normalizedContext.toFile());
        pb.redirectErrorStream(true);

        return runProcess(pb, timeout, "docker build");
    }

    public CommandResult runDetached(
            Path workDir,
            String containerName,
            String imageTag,
            int hostPort,
            int containerPort,
            Map<String, String> envVars,
            Duration timeout
    ) throws IOException, InterruptedException {

        Path normalizedWorkDir = workDir.toAbsolutePath().normalize();

        List<String> command = new ArrayList<>();
        command.add("docker");
        command.add("run");
        command.add("-d");
        command.add("--name");
        command.add(containerName);
        command.add("--restart");
        command.add("unless-stopped");
        command.add("-p");
        command.add(hostPort + ":" + containerPort);
        command.add("--memory=512m");
        command.add("--cpus=1.0");

        if (envVars != null) {
            for (Map.Entry<String, String> entry : envVars.entrySet()) {
                if (entry.getKey() == null || entry.getKey().isBlank()) {
                    continue;
                }
                command.add("-e");
                String value = entry.getValue() == null ? "" : entry.getValue();
                command.add(entry.getKey().trim() + "=" + value);
            }
        }

        command.add(imageTag);

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(normalizedWorkDir.toFile());
        pb.redirectErrorStream(true);

        if (envVars != null && !envVars.isEmpty()) {
            pb.environment().putAll(envVars);
        }

        return runProcess(pb, timeout, "docker run");
    }

    public CommandResult removeContainer(String containerName, Duration timeout)
            throws IOException, InterruptedException {

        ProcessBuilder pb = new ProcessBuilder("docker", "rm", "-f", containerName);
        pb.redirectErrorStream(true);
        return runProcess(pb, timeout, "docker rm");
    }

    public CommandResult removeImage(String imageTag, Duration timeout)
            throws IOException, InterruptedException {

        ProcessBuilder pb = new ProcessBuilder("docker", "rmi", "-f", imageTag);
        pb.redirectErrorStream(true);
        return runProcess(pb, timeout, "docker rmi");
    }

    public LiveContainerDeployment deployLive(
            Path contextDir,
            Path dockerfileAbs,
            String deploymentId,
            int containerPort,
            int hostPort,
            Map<String, String> envVars,
            Duration buildTimeout
    ) throws IOException, InterruptedException {

        String safeId = deploymentId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        String imageTag = "vertex-app:" + safeId;
        String containerName = "vertex-run-" + safeId;

        CommandResult buildRes = buildImage(contextDir, dockerfileAbs, imageTag, buildTimeout);
        if (buildRes.exitCode() != 0) {
            throw new IllegalStateException("Docker build failed:\n" + buildRes.output());
        }

        // Replace any previous container for this deployment before re-launching.
        removeContainer(containerName, Duration.ofSeconds(30));

        CommandResult runRes = runDetached(
                contextDir,
                containerName,
                imageTag,
                hostPort,
                containerPort,
                envVars,
                Duration.ofSeconds(60)
        );
        if (runRes.exitCode() != 0) {
            removeContainer(containerName, Duration.ofSeconds(30));
            throw new IllegalStateException("Docker run failed:\n" + runRes.output());
        }

        return new LiveContainerDeployment(deploymentId, containerName, imageTag, hostPort, containerPort);
    }

    public void stopDeployment(String containerName, String imageTag, boolean removeImage)
            throws IOException, InterruptedException {

        removeContainer(containerName, Duration.ofSeconds(30));
        if (removeImage && imageTag != null && !imageTag.isBlank()) {
            removeImage(imageTag, Duration.ofSeconds(30));
        }
    }

    private CommandResult runProcess(ProcessBuilder pb, Duration timeout, String label)
            throws IOException, InterruptedException {

        Process process = pb.start();
        String output;
        try (var reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n"));
        }

        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            return new CommandResult(-1, output + "\n[TIMEOUT] " + label + " exceeded " + timeout);
        }

        return new CommandResult(process.exitValue(), output);
    }
}
