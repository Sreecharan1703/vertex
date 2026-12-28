package com.vertex.vertex.service;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.LiveContainerDeployment;
import com.vertex.vertex.entity.Projects;
import com.vertex.vertex.helper.FindRootFolder;
import com.vertex.vertex.repository.ProjectsRepo;
import com.vertex.vertex.repository.UsersRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class DeployService {
    private final GithubHandlerService githubHandlerService;
    private final CleanupService cleanupService;
    private final DockerService dockerService;
    private final ProjectsRepo projectsRepo;
    private final UsersRepo usersRepo;
    private final LogStreamService logStreamService;

    @Value("${github.token}")
    private String githubtoken;
    private final Path targetDir;

    DeployService(GithubHandlerService githubHandlerService, CleanupService cleanupService, DockerService dockerService, ProjectsRepo  projectsRepo, UsersRepo usersRepo, LogStreamService logStreamService) {
        this.githubHandlerService = githubHandlerService;
        this.cleanupService = cleanupService;
        this.dockerService = dockerService;
        this.projectsRepo = projectsRepo;
        targetDir = Path.of("userproject").toAbsolutePath().normalize();
        this.usersRepo = usersRepo;
        this.logStreamService = logStreamService;
    }


    @Async("deployExecutor")
    public void deployProject(String userEmail,DeployRequest deployRequest) throws IOException, InterruptedException {
        try{
            LiveContainerDeployment liveContainerDeployment = implementProject(userEmail,deployRequest);
            Projects projects = new Projects(deployRequest.projectName(), userEmail,deployRequest.environmentVariables(),liveContainerDeployment.hostPort(),liveContainerDeployment.containerPort(),liveContainerDeployment.deploymentId());
            projectsRepo.save(projects);
            usersRepo.incrementLiveProjectCount(userEmail);
        }
        catch(Exception e){
            // remove throwing and print log here to see what went wrong. now as i throw, spring has no where to throw it. as the methos is void.
            throw new RuntimeException("error while deploying. contact admins for support");
        }
    }

    public LiveContainerDeployment implementProject(String userEmail, DeployRequest deployRequest)
            throws IOException, InterruptedException {

        String safeId = DockerFileService.toSafeId(deployRequest.projectName());
        Path workDir = targetDir.resolve(safeId + "-" + UUID.randomUUID());

        try {
            Files.createDirectories(workDir);
            githubHandlerService.cloneRepo(deployRequest.repoUrl(), githubtoken, workDir);

            Path projectRoot = FindRootFolder.resolveProjectRoot(workDir, deployRequest.techStack());

            String techStack = deployRequest.techStack() == null
                    ? ""
                    : deployRequest.techStack().trim().toUpperCase(Locale.ROOT);

            boolean isCustomDocker = Set.of("DOCKER", "DOCKERFILE").contains(techStack);
            if (!isCustomDocker) {
                dockerService.makeDockerFile(deployRequest, projectRoot);
            }
            return dockerService.runImage(deployRequest, projectRoot);
        } finally {
            cleanupService.resetFolder(targetDir);
        }
    }


    public void dropProject(String projectName,String userEmail) throws IOException, InterruptedException {
        dockerService.dropProject(projectName);
        projectsRepo.deleteById(projectName);
        usersRepo.decrementLiveProjectCount(userEmail);
    }

    public SseEmitter stream(String projectName){
        String safeId = DockerFileService.toSafeId(projectName);
        return logStreamService.subscribe(safeId);
    }
}
