package com.esprit.peerlearn.assessment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Heure a laquelle un etudiant a ouvert un quiz, fixee par le serveur. */
@Entity
@Table(name = "quiz_start", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "quiz_id"}))
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class QuizStart {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Column(nullable = false)
    private LocalDateTime startedAt;
}
