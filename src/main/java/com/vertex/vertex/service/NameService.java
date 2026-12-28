package com.vertex.vertex.service;

import com.vertex.vertex.entity.ProjectNames;
import com.vertex.vertex.entity.Users;
import com.vertex.vertex.repository.ProjectNamesRepo;
import com.vertex.vertex.repository.UsersRepo;
import org.apache.catalina.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class NameService {
    private final ProjectNamesRepo projectNamesRepo;
    private final UsersRepo  usersRepo;

    NameService(ProjectNamesRepo projectNamesRepo, UsersRepo usersRepo) {
        this.projectNamesRepo = projectNamesRepo;
        this.usersRepo = usersRepo;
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
            usersRepo.incrementNameCount(email);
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

    public Boolean allowedToGetName(String email){
        Optional<Users> user = usersRepo.findById(email);
        if(user.isPresent()){
            Users member = user.get();
            return member.getLimitOfProjectNames() > member.getNoOfReservedProjectsNames();
        }
        else throw new RuntimeException("user not found");
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean dropProjectName(String projectName, String email){
        Optional<ProjectNames> obj = projectNamesRepo.findById(projectName);
        if (obj.isEmpty()) {
            return false;
        }

        ProjectNames projectNames = obj.get();
        if (!Objects.equals(projectNames.getEmail(), email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Unable to drop the ProjectName. Contact admins for support"
            );
        }
        projectNamesRepo.delete(projectNames);
        usersRepo.decrementNameCount(email);
        return true;
    }


    public boolean isCorrectUser(String projectName,String email){
        Optional<ProjectNames> obj = projectNamesRepo.findById(projectName);
        if(obj.isPresent()){
            ProjectNames projectNames = obj.get();
            return projectNames.getEmail().equals(email);
        }
        else throw new RuntimeException("Something went wrong! contact admins for support");
    }

    public List<String> getReservedNames(String email){
        List<ProjectNames> projectNamesList = projectNamesRepo.findByEmail(email);
        List<String> reservedNames = new ArrayList<>();
        for(ProjectNames projectNames : projectNamesList){
            reservedNames.add(projectNames.getProjectName());
        }
        return reservedNames;
    }
}
