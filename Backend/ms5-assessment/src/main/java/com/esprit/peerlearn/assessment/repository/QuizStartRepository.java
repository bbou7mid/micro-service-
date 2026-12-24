package com.esprit.peerlearn.assessment.repository;

import com.esprit.peerlearn.assessment.entity.QuizStart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizStartRepository extends JpaRepository<QuizStart, Long> {
    Optional<QuizStart> findByStudentIdAndQuizId(Long studentId, Long quizId);

    void deleteByQuizId(Long quizId);
}
