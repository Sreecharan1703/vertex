package com.vertex.vertex.controller;

import com.vertex.vertex.dto.KeyValueItem;
import com.vertex.vertex.service.DeployService;
import com.vertex.vertex.service.NameService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    @GetMapping("/api/deploy")
    public String deployFromGithub(@RequestParam("repoUrl") String repoUrl,
                                   @RequestParam("projectName") String projectName,
                                   @RequestParam("techStack") String techStack,
                                   @RequestParam("environmentVariables") List<KeyValueItem> envVars,
                                   @RequestParam("listeningPortNumber") int listeningPostNumber
                                   ) throws IOException, InterruptedException {
        deployService.deployProject(userEmail,projectName,repoUrl,techStack,envVars,listeningPostNumber);
        //before giving a option to select name, force users to convert ports like 8080:8080 to ${APP_PORT}:8080. so i will override APP_PORT later
        return "done";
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
