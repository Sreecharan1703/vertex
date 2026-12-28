package com.vertex.vertex.repository;

import com.vertex.vertex.entity.ProjectNames;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectNamesRepo extends JpaRepository<ProjectNames, String> {
    public boolean existsByProjectName(String projectName);

    @Query("SELECT p.allocatedPortNumber FROM ProjectNames p WHERE p.projectName = :projectName")
    Optional<Integer> getAllocatedPortNumberByProjectName(@Param("projectName") String projectName);

    public List<ProjectNames> findByEmail(String email);
}
