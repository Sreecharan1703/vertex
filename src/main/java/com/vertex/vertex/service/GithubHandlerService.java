package com.vertex.vertex.service;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Service
public class GithubHandlerService {
    private final Path targetDir = Path.of("userproject");

    public void cloneRepo(String repoUrl, String githubToken) throws IOException {
        Path askPassScript = Files.createTempFile("git-askpass-", ".sh");
        Files.writeString(
                askPassScript,
                "#!/bin/sh\necho \"$GITHUB_TOKEN\"\n"
        );
        askPassScript.toFile().setExecutable(true);

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "git", "clone", repoUrl, targetDir.toString()
            );
            pb.redirectErrorStream(true);

            Map<String, String> env = pb.environment();
            env.put("GIT_ASKPASS", askPassScript.toAbsolutePath().toString());
            env.put("GIT_TERMINAL_PROMPT", "0");
            if (githubToken != null && !githubToken.isBlank()) {
                env.put("GITHUB_TOKEN", githubToken);
            }

            Process process = pb.start();
            String output = new String(process.getInputStream().readAllBytes());
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                String sanitized = githubToken == null ? output : output.replace(githubToken, "***");
                throw new IllegalStateException("git clone failed (" + exitCode + "): " + sanitized);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            Files.deleteIfExists(askPassScript);
        }
    }
}
