package com.vertex.vertex.service;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.KeyValueItem;
import com.vertex.vertex.entity.Projects;
import com.vertex.vertex.entity.UserProjects;
import com.vertex.vertex.helper.FindRootFolder;
import com.vertex.vertex.repository.ProjectsRepo;
import com.vertex.vertex.repository.UserProjectsRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Service
public class DeployService {
    private final GithubHandlerService githubHandlerService;
    private final CleanupService cleanupService;
    private final DockerService dockerService;
    private final UserProjectsRepo  userProjectsRepo;
    private final ProjectsRepo projectsRepo;

    @Value("${github.token}")
    private String githubtoken;
    private final Path targetDir;

    DeployService(GithubHandlerService githubHandlerService, CleanupService cleanupService, DockerService dockerService, UserProjectsRepo  userProjectsRepo,ProjectsRepo  projectsRepo) {
        this.githubHandlerService = githubHandlerService;
        this.cleanupService = cleanupService;
        this.dockerService = dockerService;
        this.userProjectsRepo = userProjectsRepo;
        this.projectsRepo = projectsRepo;
        targetDir = Path.of("userproject").toAbsolutePath().normalize();
    }


    public void deployProject(String userEmail,DeployRequest deployRequest) throws IOException, InterruptedException {
        UserProjects userProjects = new UserProjects(userEmail,deployRequest);
        //userProjectsRepo.save(userProjects);
        //job queue.
        // then remove this row from DB and retrieve userProjects.
        implementProject(userProjects);
        // save the project into DB afterwards
//        Projects projects = new Projects(projectName,userEmail,envVars);
//        projectsRepo.save(projects);
    }

    public void implementProject(UserProjects userProjects) throws IOException, RuntimeException, InterruptedException {
        cleanupService.resetFolder(targetDir);
        githubHandlerService.cloneRepo(userProjects.getRepoUrl(),githubtoken,targetDir);

        // to get the actual path to place dockerfile
        Path projectRoot = FindRootFolder.resolveProjectRoot(targetDir, userProjects.getTechStack());

        if(!userProjects.getTechStack().equals("docker")){
            dockerService.makeDockerFile(userProjects,projectRoot);
        }
        dockerService.runImage(userProjects,projectRoot);
        cleanupService.resetFolder(targetDir);
    }

    public void dropProject(String projectName) throws IOException, InterruptedException {
//        projectsRepo.deleteById(projectName);
        dockerService.dropProject(projectName);
    }
}
