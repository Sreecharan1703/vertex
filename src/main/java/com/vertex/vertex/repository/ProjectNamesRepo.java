package com.vertex.vertex.repository;

import com.vertex.vertex.entity.ProjectNames;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectNamesRepo extends JpaRepository<ProjectNames, String> {
    public boolean existsByProjectName(String projectName);
    public int getAllocatedPortNumberByProjectName(String projectName);
}
