package com.vertex.vertex.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.boot.context.properties.bind.DefaultValue;

@Entity
@RequiredArgsConstructor
@Getter
@Setter
@ToString
public class Users {
    @Id
    String email;
    String userName;
    int noOfProject;
}
