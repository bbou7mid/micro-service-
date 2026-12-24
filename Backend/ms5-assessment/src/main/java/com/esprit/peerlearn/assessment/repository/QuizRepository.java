package com.esprit.peerlearn.assessment.repository;

import com.esprit.peerlearn.assessment.entity.Difficulty;
import com.esprit.peerlearn.assessment.entity.Quiz;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findAllByCourseId(Long courseId, Pageable pageable);

    List<Quiz> findAllByDifficulty(Difficulty difficulty, Pageable pageable);

    List<Quiz> findAllByCourseIdAndDifficulty(Long courseId, Difficulty difficulty, Pageable pageable);

    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.id = :id")
    Quiz findByIdWithQuestions(Long id);
}
