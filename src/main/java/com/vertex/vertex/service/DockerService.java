package com.vertex.vertex.service;

import com.vertex.vertex.dto.CommandResult;
import com.vertex.vertex.entity.UserProjects;
import com.vertex.vertex.factory.DockerfileFactory;
import com.vertex.vertex.helper.EnvListToMapConverter;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

@Service
public class DockerService {
    private final DockerComposeService dockerComposeService;
    DockerService(DockerComposeService dockerComposeService) {
        this.dockerComposeService = dockerComposeService;
    }

    public void makeDockerFile(UserProjects userProjects,Path targetDir) throws IOException {
        String techStack =  userProjects.getTechStack();
        Path generatedDockerfile = targetDir.resolve(".vertex.Dockerfile");

        Files.writeString(
                generatedDockerfile,
                DockerfileFactory.forStack(techStack),
                StandardCharsets.UTF_8
        );
    }

    public void runImage(UserProjects userProjects,Path targetDir) throws IOException, InterruptedException {
        List<Path> composeFiles = dockerComposeService.findComposeFile(targetDir, 3);

        if (!composeFiles.isEmpty()) {
            Map<String, String> envMap = EnvListToMapConverter.toEnvMap(userProjects.getEnvironmentVariables());
            String projectName =  userProjects.getProjectName();

            Path composeFilePath = dockerComposeService.selectComposeFile(targetDir, composeFiles);

            CommandResult up = dockerComposeService.runCompose(
                    targetDir,
                    composeFilePath,
                    projectName,
                    envMap,
                    Duration.ofMinutes(5),
                    "up", "--build", "--abort-on-container-exit"
            );
            if (up.exitCode() != 0) {
                throw new IllegalStateException("Compose up failed:\n" + up.output());
            }
        }
        else{
            // Case 2: docker build + docker run --rm
        }
    }
}
