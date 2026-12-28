package com.vertex.vertex.service;

import com.vertex.vertex.dto.CommandResult;
import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.LiveContainerDeployment;
import com.vertex.vertex.factory.DockerfileFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Service
public class DockerFileService {

    private final LogStreamService logStreamService;

    public DockerFileService(LogStreamService logStreamService) {
        this.logStreamService = logStreamService;
    }

    public void makeDockerFile(DeployRequest deployRequest, Path targetDir) throws IOException {
        String techStack = deployRequest.techStack();
        Path normalizedDir = targetDir.toAbsolutePath().normalize();
        Files.createDirectories(normalizedDir);

        Path generatedDockerfile = normalizedDir.resolve("Dockerfile");
        Files.writeString(
                generatedDockerfile,
                DockerfileFactory.forStack(techStack),
                StandardCharsets.UTF_8
        );

        ensureDockerignore(normalizedDir);
    }

    private void ensureDockerignore(Path dir) throws IOException {
        Path dockerignore = dir.resolve(".dockerignore");
        if (Files.notExists(dockerignore)) {
            Files.writeString(
                    dockerignore,
                    ".git\nnode_modules\ndist\nbuild\ntarget\n",
                    StandardCharsets.UTF_8
            );
        }
    }

    public static String toSafeId(String deploymentId) {
        if (deploymentId == null) {
            throw new IllegalArgumentException("deploymentId is required");
        }
        String safeId = deploymentId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        if (safeId.isBlank()) {
            throw new IllegalArgumentException("Invalid deploymentId: " + deploymentId);
        }
        return safeId;
    }

    public List<Path> findDockerfiles(Path root, int maxDepth) throws IOException {
        Set<String> ignoredDirs = Set.of(
                ".git", "node_modules", "target", "build", "dist", ".venv", "venv", "__pycache__"
        );

        Path normalizedRoot = root.toAbsolutePath().normalize();
        if (Files.notExists(normalizedRoot)) {
            return List.of();
        }

        try (var stream = Files.find(normalizedRoot, maxDepth, (path, attrs) ->
                attrs.isRegularFile() && path.getFileName().toString().equals("Dockerfile")
        )) {
            return stream
                    .filter(path -> {
                        for (Path part : normalizedRoot.relativize(path)) {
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

    public CommandResult buildImage(
            Path contextDir,
            Path dockerfileAbs,
            String imageTag,
            Duration timeout
    ) throws IOException, InterruptedException {
        return buildImage(contextDir, dockerfileAbs, imageTag, timeout, null);
    }

    public CommandResult buildImage(
            Path contextDir,
            Path dockerfileAbs,
            String imageTag,
            Duration timeout,
            Consumer<String> onLine
    ) throws IOException, InterruptedException {

        Path normalizedContext = contextDir.toAbsolutePath().normalize();
        Path normalizedDockerfile = dockerfileAbs.toAbsolutePath().normalize();

        // Also speeds up custom-Dockerfile repos where makeDockerFile() wasn't called
        ensureDockerignore(normalizedContext);

        ProcessBuilder pb = new ProcessBuilder(
                "docker", "build",
                "--progress=plain",
                "-t", imageTag,
                "-f", normalizedDockerfile.toString(),
                normalizedContext.toString()
        );
        pb.directory(normalizedContext.toFile());
        pb.redirectErrorStream(true);

        return runProcess(pb, timeout, "docker build", onLine);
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
        return runDetached(workDir, containerName, imageTag, hostPort, containerPort, envVars, timeout, null);
    }

    public CommandResult runDetached(
            Path workDir,
            String containerName,
            String imageTag,
            int hostPort,
            int containerPort,
            Map<String, String> envVars,
            Duration timeout,
            Consumer<String> onLine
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

        return runProcess(pb, timeout, "docker run", onLine);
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

        String safeId = toSafeId(deploymentId);
        String imageTag = "vertex-app:" + safeId;
        String containerName = "vertex-run-" + safeId;
        Consumer<String> onLine = line -> logStreamService.sendLog(safeId, line);

        try {
            logStreamService.sendLog(safeId, "[vertex] Building image " + imageTag + "...");

            CommandResult buildRes = buildImage(contextDir, dockerfileAbs, imageTag, buildTimeout, onLine);
            if (buildRes.exitCode() != 0) {
                logStreamService.sendLog(safeId, "[vertex] Docker build failed (exit code " + buildRes.exitCode() + ").");
                logStreamService.complete(safeId, "BUILD_FAILED");
                throw new IllegalStateException("Docker build failed:\n" + buildRes.output());
            }

            logStreamService.sendLog(safeId, "[vertex] Build succeeded. Starting container...");

            // Replace any previous container for this deployment before re-launching.
            removeContainer(containerName, Duration.ofSeconds(30));

            CommandResult runRes = runDetached(
                    contextDir,
                    containerName,
                    imageTag,
                    hostPort,
                    containerPort,
                    envVars,
                    Duration.ofSeconds(60),
                    onLine
            );
            if (runRes.exitCode() != 0) {
                removeContainer(containerName, Duration.ofSeconds(30));
                logStreamService.sendLog(safeId, "[vertex] Container failed to start (exit code " + runRes.exitCode() + ").");
                logStreamService.complete(safeId, "RUN_FAILED");
                throw new IllegalStateException("Docker run failed:\n" + runRes.output());
            }

            logStreamService.sendLog(safeId, "[vertex] Deployed on host port " + hostPort + " -> container port " + containerPort);
            logStreamService.complete(safeId, "DEPLOY_SUCCESS");

            return new LiveContainerDeployment(deploymentId, containerName, imageTag, hostPort, containerPort);
        } finally {
            // Safe no-op if BUILD_FAILED, RUN_FAILED, or DEPLOY_SUCCESS was already sent
            logStreamService.complete(safeId, "DEPLOY_FAILED");
        }
    }

    public void stopDeployment(String containerName, String imageTag, boolean removeImage)
            throws IOException, InterruptedException {

        removeContainer(containerName, Duration.ofSeconds(30));
        if (removeImage && imageTag != null && !imageTag.isBlank()) {
            removeImage(imageTag, Duration.ofSeconds(30));
        }
    }

    public void stopByDeploymentId(String deploymentId, boolean removeImage)
            throws IOException, InterruptedException {

        String safeId = toSafeId(deploymentId);
        stopDeployment("vertex-run-" + safeId, "vertex-app:" + safeId, removeImage);
    }

    private CommandResult runProcess(ProcessBuilder pb, Duration timeout, String label)
            throws IOException, InterruptedException {
        return runProcess(pb, timeout, label, null);
    }

    private CommandResult runProcess(ProcessBuilder pb, Duration timeout, String label, Consumer<String> onLine)
            throws IOException, InterruptedException {

        pb.redirectErrorStream(true);
        Process process = pb.start();
        StringBuffer output = new StringBuffer();

        Thread outputReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() > 0) {
                        output.append('\n');
                    }
                    output.append(line);

                    if (onLine != null) {
                        try {
                            onLine.accept(line);
                        } catch (Exception ignored) {
                            // Never let a disconnected browser tab kill the Docker build
                        }
                    }
                }
            } catch (IOException ignored) {
                // Stream closes when process exits or is destroyed on timeout
            }
        });
        outputReader.setDaemon(true);
        outputReader.start();

        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            outputReader.join(2000);
            String timeoutMsg = "[TIMEOUT] " + label + " exceeded " + timeout;
            if (onLine != null) {
                try {
                    onLine.accept(timeoutMsg);
                } catch (Exception ignored) {
                }
            }
            return new CommandResult(-1, output + "\n" + timeoutMsg);
        }

        outputReader.join(2000);
        return new CommandResult(process.exitValue(), output.toString());
    }
}
