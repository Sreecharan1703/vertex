package com.vertex.vertex.dto;

import java.util.List;

public record DeployRequest(
        String repoUrl,
        String projectName,
        String techStack,
        List<KeyValueItem> environmentVariables,
        int listeningPortNumber
) {
    public DeployRequest withRepoUrl(String repoUrl) {
        return new DeployRequest(repoUrl, projectName, techStack, environmentVariables, listeningPortNumber);
    }
}
