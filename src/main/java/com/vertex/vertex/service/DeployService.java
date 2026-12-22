package com.vertex.vertex.service;

import com.vertex.vertex.dto.KeyValueItem;
import com.vertex.vertex.entity.UserProjects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Service
public class DeployService {
    private final GithubHandlerService githubHandlerService;
    private final CleanupService cleanupService;
    private final DockerService dockerService;
    DeployService(GithubHandlerService githubHandlerService, CleanupService cleanupService, DockerService dockerService) {
        this.githubHandlerService = githubHandlerService;
        this.cleanupService = cleanupService;
        this.dockerService = dockerService;
    }

    @Value("${github.token}")
    private String githubtoken;
    private final Path targetDir = Path.of("userproject").toAbsolutePath().normalize();

    public void deployProject(String userEmail, String projectName, String repoUrl, String techStack, List<KeyValueItem> envVars,int listeningPortNumber) throws IOException, InterruptedException {
        UserProjects userProjects = new UserProjects(userEmail,projectName,repoUrl,techStack,envVars,listeningPortNumber);
        implementProject(userProjects);
    }

    public void implementProject(UserProjects userProjects) throws IOException, RuntimeException, InterruptedException {
        cleanupService.resetFolder(targetDir);
        githubHandlerService.cloneRepo(userProjects.getRepoUrl(),githubtoken,targetDir);

        if(!userProjects.getTechStack().equals("docker")){
            dockerService.makeDockerFile(userProjects,targetDir);
        }
        dockerService.runImage(userProjects,targetDir);
        cleanupService.resetFolder(targetDir);
    }
}
