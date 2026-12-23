package com.vertex.vertex.controller;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.KeyValueItem;
import com.vertex.vertex.service.DeployService;
import com.vertex.vertex.service.NameService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
public class MainController {
    private final DeployService deployService;
    private final NameService nameService;
    MainController(DeployService deployService, NameService nameService) {
        this.deployService = deployService;
        this.nameService = nameService;
    }

    // how to get this?
    String userEmail = "admin@gmail.com";

    @PostMapping("/api/deploy")
    public void deployFromGithub(@RequestBody DeployRequest request
                                   ) throws IOException, InterruptedException {
        // if repoUrl doesn't end with ".git" , then we need to say user

        deployService.deployProject(userEmail,request);
        //before giving a option to select name, force users to convert ports like 8080:8080 to ${APP_PORT}:8080. so i will override APP_PORT later
    }

    @PostMapping("/api/drop")
    public void dropProject(@RequestParam("projectName") String projectName) throws IOException, InterruptedException {
        deployService.dropProject(projectName);
    }

    @GetMapping("/api/verifyname")
    public boolean isNameAvailable(@RequestParam("name") String name){
        // if name is present in db, it is not available to claim.
        return !nameService.verifyName(name);
    }

    @GetMapping("/api/reservename")
    public boolean reserveName(@RequestParam("name") String name){
        return nameService.reserveName(name,userEmail);
    }
}
