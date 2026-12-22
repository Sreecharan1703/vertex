package com.vertex.vertex.entity;

import com.vertex.vertex.dto.DeployRequest;
import com.vertex.vertex.dto.KeyValueItem;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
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

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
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

    public UserProjects(String userEmail, DeployRequest deployRequest) {
        this.email = userEmail;
        this.repoUrl = deployRequest.repoUrl();
        this.projectName = deployRequest.projectName();
        this.techStack = deployRequest.techStack();
        this.listeningPortNumber = deployRequest.listeningPortNumber();
        this.environmentVariables = deployRequest.environmentVariables() == null
                ? new ArrayList<>()
                : new ArrayList<>(deployRequest.environmentVariables());
    }

    public UserProjects() {}
}
