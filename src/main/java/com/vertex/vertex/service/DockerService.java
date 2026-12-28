package com.vertex.vertex.service;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.LiveContainerDeployment;
import com.vertex.vertex.helper.EnvListToMapConverter;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class DockerService {
    private final DockerFileService dockerFileService;
    private final NameService nameService;

    public DockerService(DockerFileService dockerFileService, NameService nameService) {
        this.dockerFileService = dockerFileService;
        this.nameService = nameService;
    }

    public void makeDockerFile(DeployRequest deployRequest, Path targetDir) throws IOException {
        dockerFileService.makeDockerFile(deployRequest, targetDir);
    }

    public LiveContainerDeployment runImage(DeployRequest deployRequest, Path targetDir) throws IOException, InterruptedException {
        Map<String, String> envMap = EnvListToMapConverter.toEnvMap(deployRequest.environmentVariables());
        String projectName = deployRequest.projectName();
        int allocatedPortNumber = nameService.getAllocatedPortNumber(projectName);
        int containerPort = deployRequest.listeningPortNumber();

        List<Path> dockerfiles = dockerFileService.findDockerfiles(targetDir, 3);
        if (dockerfiles.isEmpty()) {
            throw new IllegalStateException("No Dockerfile found in " + targetDir);
        }

        Path normalizedRoot = targetDir.toAbsolutePath().normalize();
        Path dockerfileRel = dockerfiles.get(0);
        Path dockerfileAbs = normalizedRoot.resolve(dockerfileRel).normalize();
        Path contextDir = dockerfileRel.getParent() == null
                ? normalizedRoot
                : normalizedRoot.resolve(dockerfileRel.getParent()).normalize();

        return dockerFileService.deployLive(
                contextDir,
                dockerfileAbs,
                projectName,
                containerPort,
                allocatedPortNumber,
                envMap,
                Duration.ofMinutes(5)
        );
    }

    public void dropProject(String projectName) throws IOException, InterruptedException {
        String safeId = DockerFileService.toSafeId(projectName);
        String containerName = "vertex-run-" + safeId;
        String imageTag = "vertex-app:" + safeId;

        dockerFileService.stopDeployment(containerName, imageTag, true);
    }
}
