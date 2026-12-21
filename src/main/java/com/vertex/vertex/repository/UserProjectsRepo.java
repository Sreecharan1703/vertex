package com.vertex.vertex.repository;

import com.vertex.vertex.entity.UserProjects;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserProjectsRepo extends JpaRepository<UserProjects, String> {
}
