package com.vertex.vertex.service;

import com.vertex.vertex.dto.CommandResult;
import com.vertex.vertex.dto.LiveContainerDeployment;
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
    private final DockerFileService dockerFileService;
    private final NameService nameService;
    DockerService(DockerComposeService dockerComposeService,DockerFileService dockerFileService,NameService nameService) {
        this.dockerComposeService = dockerComposeService;
        this.dockerFileService = dockerFileService;
        this.nameService = nameService;
    }

    public void makeDockerFile(UserProjects userProjects, Path targetDir) throws IOException {
        dockerFileService.makeDockerFile(userProjects,targetDir);
    }

    public void runImage(UserProjects userProjects,Path targetDir) throws IOException, InterruptedException {
        List<Path> composeFiles = dockerComposeService.findComposeFile(targetDir, 3);
        Map<String, String> envMap = EnvListToMapConverter.toEnvMap(userProjects.getEnvironmentVariables());
        String projectName = userProjects.getProjectName();
        int allocatedPortNumber = nameService.getAllocatedPortNumber(projectName);

        if (!composeFiles.isEmpty()) {
            Path composeFilePath = dockerComposeService.selectComposeFile(targetDir, composeFiles);
            Path overrideFile = dockerComposeService.writeComposePortOverride(targetDir, "app", 8080, allocatedPortNumber);

            CommandResult up = dockerComposeService.runCompose(
                    targetDir,
                    composeFilePath,
                    overrideFile,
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
            List<Path> dockerfiles = dockerFileService.findDockerfiles(targetDir,3);
            Path normalizedRoot = targetDir.toAbsolutePath().normalize();
            Path dockerfileRel = dockerfiles.get(0);
            Path dockerfileAbs = normalizedRoot.resolve(dockerfileRel).normalize();
            Path contextDir = dockerfileRel.getParent() == null
                    ? normalizedRoot
                    : normalizedRoot.resolve(dockerfileRel.getParent()).normalize();

            LiveContainerDeployment live = dockerFileService.deployLive(
                    contextDir,
                    dockerfileAbs,
                    projectName,
                    userProjects.getListeningPortNumber(),
                    allocatedPortNumber,
                    envMap,
                    Duration.ofMinutes(5)
            );
        }
    }

    public void dropProject(String projectName) throws IOException, InterruptedException {
        String safeId = DockerFileService.toSafeId(projectName);
        String containerName = "vertex-run-" + safeId;
        String imageTag = "vertex-app:" + safeId;

        dockerFileService.stopDeployment(containerName, imageTag, true);
        dockerComposeService.stopDeployment(safeId);
    }
}
