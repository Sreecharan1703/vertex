package com.vertex.vertex.service;

import com.vertex.vertex.entity.Projects;
import com.vertex.vertex.repository.ProjectsRepo;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectService {
    public final ProjectsRepo projectsRepo;
    public ProjectService(ProjectsRepo projectsRepo) {
        this.projectsRepo = projectsRepo;
    }

    public List<Projects> getProjectsForUser(String email) {
        return projectsRepo.findByEmail(email);
    }
}
