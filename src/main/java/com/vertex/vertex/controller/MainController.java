package com.vertex.vertex.controller;

import com.vertex.vertex.service.GithubHandlerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
public class MainController {
    GithubHandlerService githubHandlerService;
    MainController(GithubHandlerService githubHandlerService) {
        this.githubHandlerService = githubHandlerService;
    }

    @Value("${github.token}")
    private String githubtoken;

    @GetMapping("/api/clone")
    public String cloneFromGithub(@RequestParam String url) throws IOException {
        githubHandlerService.cloneRepo(url,githubtoken);
        return "done";
    }
}
