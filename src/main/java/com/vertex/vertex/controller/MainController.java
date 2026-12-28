package com.vertex.vertex.controller;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.UserDetails;
import com.vertex.vertex.entity.Users;
import com.vertex.vertex.service.DeployService;
import com.vertex.vertex.service.NameService;
import com.vertex.vertex.service.UsersService;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.security.Principal;
import java.util.Map;

@RestController
public class MainController {
    private final DeployService deployService;
    private final NameService nameService;
    private final UsersService usersService;

    MainController(DeployService deployService, NameService nameService, UsersService usersService) {
        this.deployService = deployService;
        this.nameService = nameService;
        this.usersService = usersService;
    }

    // i will get this later after attaching spring security.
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
                    .body(Map.of("error", "Deployment queue is full. Try again few minutes later. If issue persists, contact me (Sreecharan Kesireddy)"));
        }

        return ResponseEntity.accepted().body(Map.of(
                "projectName", request.projectName(),
                "status", "QUEUED"
        ));
    }

    @PostMapping("/api/drop")
    public ResponseEntity<Map<String,String>> dropProject(@RequestParam("projectName") String projectName) throws IOException, InterruptedException {
        if(!nameService.verifyName(projectName)){
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                    "error", "Project name is invalid."
            ));
        }
        deployService.dropProject(projectName,userEmail);
        return ResponseEntity.accepted().body(Map.of(
                "projectName", projectName,
                "status", "DROPPED"
        ));
    }

    @GetMapping("/api/verifyname")
    public ResponseEntity<Map<String,String>> isNameAvailable(@RequestParam("projectName") String projectName){
        // if name is present in db, it is not available to claim.
        boolean inDb = nameService.verifyName(projectName);
        if(!inDb) return ResponseEntity.ok(Map.of(
                "message","The Name is available to claim!"
        ));
        else return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "The Name is already in use!"
        ));
    }

    @GetMapping("/api/reservename")
    public ResponseEntity<Map<String,String>> reserveName(@RequestParam("projectName") String projectName){
        if(!nameService.allowedToGetName(userEmail)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", "You Have reached the limit of Project Names. Delete any existing Names or contact admins to increase your limit."
            ));
        }

        boolean reserved = nameService.reserveName(projectName,userEmail);
        if(reserved) return ResponseEntity.ok(Map.of(
                "message","Congrats! the name is yours."
        ));
        else return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "Someone reserved the name just a moment ago. Good Luck with other name!. If issue persists, contact admins"
        ));
    }

    @GetMapping("api/dropname")
    public ResponseEntity<Map<String,String>> dropName(@RequestParam("projectName") String projectName){
        boolean deleted = nameService.dropProjectName(projectName,userEmail);
        if(deleted){
            return ResponseEntity.ok(Map.of(
                    "message","The Name is deleted successfully!"
            ));
        }
        else return ResponseEntity.badRequest().body(Map.of(
                "error", "Error in Deleting the Project Name. If issue persists, contact admins"
        ));
    }

    @PostMapping("/api/register")
    public ResponseEntity<Map<String,String>> registerUser(@RequestBody UserDetails userDetails){
        if(usersService.userExists(userEmail)){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", "User already exists!"
            ));
        }

        boolean added = usersService.addUser(new Users(userDetails));

        if(!added) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "error while registering user! try again. if issue persists, contact admins"
        ));

        return ResponseEntity.ok(Map.of(
                "message","User has been successfully registered!"
        ));
    }


    @GetMapping(value = "/api/deploy/{projectName}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs(@PathVariable String projectName) {
        // Verify principal.getName() owns projectName before subscribing
        return deployService.stream(projectName);
    }
}
