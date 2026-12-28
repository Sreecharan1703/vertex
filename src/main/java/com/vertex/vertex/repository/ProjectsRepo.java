package com.vertex.vertex.repository;

import com.vertex.vertex.entity.Projects;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectsRepo extends JpaRepository<Projects, String> {
    List<Projects> findByEmail(String email);
}
