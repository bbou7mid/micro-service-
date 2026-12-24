package com.esprit.peerlearn.assessment.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "known_course")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class KnownCourse {
    @Id
    private Long id;
    private String title;
}
