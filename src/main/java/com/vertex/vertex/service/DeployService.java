package com.vertex.vertex.service;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.entity.Projects;
import com.vertex.vertex.helper.FindRootFolder;
import com.vertex.vertex.repository.ProjectsRepo;
import com.vertex.vertex.repository.UsersRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

@Service
public class DeployService {
    private final GithubHandlerService githubHandlerService;
    private final CleanupService cleanupService;
    private final DockerService dockerService;
    private final ProjectsRepo projectsRepo;
    private final UsersRepo usersRepo;

    @Value("${github.token}")
    private String githubtoken;
    private final Path targetDir;

    DeployService(GithubHandlerService githubHandlerService, CleanupService cleanupService, DockerService dockerService, ProjectsRepo  projectsRepo, UsersRepo usersRepo) {
        this.githubHandlerService = githubHandlerService;
        this.cleanupService = cleanupService;
        this.dockerService = dockerService;
        this.projectsRepo = projectsRepo;
        targetDir = Path.of("userproject").toAbsolutePath().normalize();
        this.usersRepo = usersRepo;
    }


    @Async("deployExecutor")
    public void deployProject(String userEmail,DeployRequest deployRequest) throws IOException, InterruptedException {
        try{
            implementProject(userEmail,deployRequest);
            Projects projects = new Projects(deployRequest.projectName(), userEmail,deployRequest.environmentVariables());
            projectsRepo.save(projects);
            usersRepo.incrementLiveProjectCount(userEmail);
        }
        catch(Exception e){
            e.printStackTrace();
            // remove throwing and print log here to see what went wrong. now as i throw, spring has no where to throw it. as the methos is void.
            throw new RuntimeException("error while deploying. contact admins for support");
        }
    }

    public void implementProject(String userEmail,DeployRequest deployRequest) throws IOException, RuntimeException, InterruptedException {
        cleanupService.resetFolder(targetDir);
        githubHandlerService.cloneRepo(deployRequest.repoUrl(),githubtoken,targetDir);

        // to get the actual path to place dockerfile
        Path projectRoot = FindRootFolder.resolveProjectRoot(targetDir, deployRequest.techStack());

        if(!deployRequest.techStack().equalsIgnoreCase("docker")){
            dockerService.makeDockerFile(deployRequest,projectRoot);
        }
        dockerService.runImage(deployRequest,projectRoot);
        cleanupService.resetFolder(targetDir);
    }

    public void dropProject(String projectName,String userEmail) throws IOException, InterruptedException {
        dockerService.dropProject(projectName);
        projectsRepo.deleteById(projectName);
        usersRepo.decrementLiveProjectCount(userEmail);
    }
}
