package com.vertex.vertex.entity;

import com.vertex.vertex.dto.UserDetails;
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
    int noOfProjectsLive;
    int noOfReservedProjectsNames;
    int limitOfProjectNames;

    public Users(String email,String userName){
        this.email = email;
        this.userName = userName;
        this.noOfProjectsLive = 0;
        this.noOfReservedProjectsNames = 0;
        this.limitOfProjectNames = 3;
    }
}
