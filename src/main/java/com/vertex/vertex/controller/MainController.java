package com.vertex.vertex.controller;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.LiveContainerDeployment;
import com.vertex.vertex.dto.UserDetails;
import com.vertex.vertex.entity.Users;
import com.vertex.vertex.service.DeployService;
import com.vertex.vertex.service.NameService;
import com.vertex.vertex.service.ProjectService;
import com.vertex.vertex.service.UsersService;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
public class MainController {
    private final DeployService deployService;
    private final NameService nameService;
    private final UsersService usersService;
    private final ProjectService projectService;

    MainController(DeployService deployService, NameService nameService, UsersService usersService,ProjectService projectService) {
        this.deployService = deployService;
        this.nameService = nameService;
        this.usersService = usersService;
        this.projectService = projectService;
    }

    @PostMapping("/api/deploy")
    public ResponseEntity<Map<String, String>> deployFromGithub(@AuthenticationPrincipal OidcUser user, @RequestBody DeployRequest request
                                   ) throws IOException, InterruptedException {
        String userEmail = user.getEmail();

        if (!nameService.isCorrectUser(request.projectName(), userEmail)){
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

        // to remove and spaces and / characters from end.
        request = request.withRepoUrl(request.repoUrl().replaceAll("[\\s/]+$", ""));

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
    public ResponseEntity<Map<String,String>> dropProject(@AuthenticationPrincipal OidcUser user,@RequestParam("projectName") String projectName) throws IOException, InterruptedException {
        String userEmail = user.getEmail();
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
    public ResponseEntity<Map<String,String>> reserveName(@AuthenticationPrincipal OidcUser user,@RequestParam("projectName") String projectName){
        String userEmail = user.getEmail();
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

    @GetMapping("/api/dropname")
    public ResponseEntity<Map<String,String>> dropName(@AuthenticationPrincipal OidcUser user,@RequestParam("projectName") String projectName) throws IOException, InterruptedException {
        String userEmail = user.getEmail();
        dropProject(user,projectName); // need to remove any running project on port.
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
    public ResponseEntity<Map<String,String>> registerUser(@AuthenticationPrincipal OidcUser user){
        String userEmail = user.getEmail();
        String userName = user.getFullName();
        if(usersService.userExists(userEmail)){
            return ResponseEntity.ok().body(Map.of(
                    "status","ALREADY_REGISTERED"
            ));
        }

        boolean added = usersService.addUser(new Users(userEmail,userName));

        if(!added) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "error while registering user! try again. if issue persists, contact admins"
        ));

        return ResponseEntity.ok(Map.of(
                "message","User has been successfully registered!"
        ));
    }


    @GetMapping(value = "/api/deploy/{projectName}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs(@AuthenticationPrincipal OidcUser user,@PathVariable String projectName) throws IllegalAccessException {
        String userEmail = user.getEmail();
        if(nameService.isCorrectUser(projectName,userEmail)){
            return deployService.stream(projectName);
        }
        else{
            throw new IllegalAccessException("user cannot view others logs");
        }
    }

    @GetMapping("/api/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal OidcUser user) {
        String email = user.getEmail();
        int usedNames = usersService.countUsedNames(email);
        int maxNames = usersService.getMaxNamesLimit(email);

        return ResponseEntity.ok(Map.of(
                "email", email,
                "name", user.getFullName() != null ? user.getFullName() : email,
                "usedNames", usedNames,
                "maxNames", maxNames
        ));
    }

    @GetMapping("/api/projects")
    public ResponseEntity<List> getUserProjects(@AuthenticationPrincipal OidcUser user) {
        String email = user.getEmail();
        return ResponseEntity.ok(projectService.getProjectsForUser(email));
    }

    @GetMapping("/api/names")
    public ResponseEntity<List<String>> getUserNames(@AuthenticationPrincipal OidcUser user) {
        return ResponseEntity.ok(nameService.getReservedNames(user.getEmail()));
    }

}
