package com.vertex.vertex.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString
public class ProjectNames {
    @Id
    String email;
    String projectName;

    @Column(unique = true)
    int allocatedPortNumber;
}
