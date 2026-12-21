package com.vertex.vertex.repository;

import com.vertex.vertex.entity.Projects;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectsRepo extends JpaRepository<Projects, String> {
}
