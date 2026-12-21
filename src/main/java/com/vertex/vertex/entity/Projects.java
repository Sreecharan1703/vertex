package com.vertex.vertex.entity;

import com.vertex.vertex.dto.KeyValueItem;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Entity
@RequiredArgsConstructor
@Getter
@Setter
@ToString
public class Projects {
    @Id
    String projectName;
    String email;
    List<KeyValueItem> environmentVariables;
    //stats
}
