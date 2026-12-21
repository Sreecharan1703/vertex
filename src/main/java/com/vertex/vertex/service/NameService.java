package com.vertex.vertex.service;

import com.vertex.vertex.entity.ProjectNames;
import com.vertex.vertex.repository.ProjectNamesRepo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NameService {
    private final ProjectNamesRepo projectNamesRepo;
    NameService(ProjectNamesRepo projectNamesRepo) {
        this.projectNamesRepo = projectNamesRepo;
    }

    public boolean verifyName(String name){
        return projectNamesRepo.existsByProjectName(name);
    }

    @Transactional
    public boolean reserveName(String name,String email){
        if(verifyName(name)){
            return false;
        }
        try{
            ProjectNames projectNames = new ProjectNames(email,name);
            projectNamesRepo.saveAndFlush(projectNames);
            return true;
        }
        catch(DataIntegrityViolationException e){
            return false;
        }
    }
}
