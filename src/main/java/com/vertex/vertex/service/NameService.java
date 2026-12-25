package com.vertex.vertex.service;

import com.vertex.vertex.entity.ProjectNames;
import com.vertex.vertex.repository.ProjectNamesRepo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class NameService {
    private final ProjectNamesRepo projectNamesRepo;
    NameService(ProjectNamesRepo projectNamesRepo) {
        this.projectNamesRepo = projectNamesRepo;
    }

    private static final AtomicInteger openHostPort = new AtomicInteger(20001);

    public boolean verifyName(String name){
        return projectNamesRepo.existsByProjectName(name);
    }

    public boolean reserveName(String name,String email){
        if(verifyName(name)){
            return false;
        }
        try{
            int allocatedPort = openHostPort.getAndIncrement();
            ProjectNames projectNames = new ProjectNames(name,email,allocatedPort);
            projectNamesRepo.saveAndFlush(projectNames);
            return true;
        }
        catch(DataIntegrityViolationException e){
            return false;
        }
    }

    public int getAllocatedPortNumber(String name) throws RuntimeException{
        Optional<Integer> result = projectNamesRepo.getAllocatedPortNumberByProjectName(name);
        if(result.isPresent()){
            return result.get();
        }
        else{
            throw new RuntimeException("allocated port number not found with given projectName");
        }
    }
}
