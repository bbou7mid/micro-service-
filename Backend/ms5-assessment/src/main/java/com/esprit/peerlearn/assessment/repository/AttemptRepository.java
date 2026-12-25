package com.esprit.peerlearn.assessment.repository;

import com.esprit.peerlearn.assessment.entity.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    Optional<Attempt> findByStudentIdAndQuizId(Long studentId, Long quizId);

    @Query("SELECT a FROM Attempt a JOIN FETCH a.quiz WHERE a.studentId = :studentId ORDER BY a.submittedAt DESC")
    List<Attempt> findAllByStudentIdOrderBySubmittedAtDesc(Long studentId);

    boolean existsByStudentIdAndQuizId(Long studentId, Long quizId);

    boolean existsByQuizId(Long quizId);

    @Query("SELECT DISTINCT a.quiz.id FROM Attempt a")
    Set<Long> findAnsweredQuizIds();

    @Query("SELECT a FROM Attempt a JOIN FETCH a.quiz WHERE a.eventSent = false ORDER BY a.id")
    List<Attempt> findUnsentEvents();
}
