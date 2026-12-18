package com.vertex.vertex.service;

import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class GithubHandlerService {
    public void cloneRepo(String repoUrl) throws IOException {
        ProcessBuilder pb = new ProcessBuilder("git","clone","--depth","1",repoUrl);
        pb.start();
    }
}
