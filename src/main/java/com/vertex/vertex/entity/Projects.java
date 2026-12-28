package com.vertex.vertex.entity;

import com.vertex.vertex.dto.KeyValueItem;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
public class Projects {
    @Id
    String projectName;
    String email;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    List<KeyValueItem> environmentVariables;

    int hostPort;
    int containerPort;
    String deploymentId;
}
