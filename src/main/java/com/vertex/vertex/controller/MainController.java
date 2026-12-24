package com.vertex.vertex.controller;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.KeyValueItem;
import com.vertex.vertex.service.DeployService;
import com.vertex.vertex.service.NameService;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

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
    public ResponseEntity<Map<String, String>> deployFromGithub(@RequestBody DeployRequest request
                                   ) throws IOException, InterruptedException {
        // if repoUrl doesn't end with ".git" , then we need to add it
        if(!(request.repoUrl().endsWith(".git"))){
            request = request.withRepoUrl(request.repoUrl()+".git");
        }

        // ** before giving a option to select name, force users to convert ports like 8080:8080 to ${APP_PORT}:8080. so i will override APP_PORT later

        try {
            deployService.deployProject(userEmail,request);
        } catch (TaskRejectedException ex) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Deployment queue is full. Try again shortly."));
        }

        return ResponseEntity.accepted().body(Map.of(
                "projectName", request.projectName(),
                "status", "QUEUED"
        ));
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
