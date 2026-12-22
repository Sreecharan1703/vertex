package com.vertex.vertex.entity;

import com.vertex.vertex.dto.KeyValueItem;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

import java.util.List;

@Entity
@Getter
@Setter
@ToString
public class UserProjects {
    @Id
    String projectName;
    String email;
    String repoUrl;
    String techStack;
    List<KeyValueItem> environmentVariables;
    int listeningPortNumber;

    public UserProjects(String userEmail, String projectName, String repoUrl, String techStack, List<KeyValueItem> envVars,int listeningPortNumber) {
        this.email = userEmail;
        this.projectName = projectName;
        this.repoUrl = repoUrl;
        this.techStack = techStack;
        this.environmentVariables = envVars;
        this.listeningPortNumber = listeningPortNumber;
    }

    public UserProjects() {}
}
