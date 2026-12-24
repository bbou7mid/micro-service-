package com.peerlearn.analytics.repository;

import com.peerlearn.analytics.entity.QuizStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuizStatRepository extends JpaRepository<QuizStat, Long> {

    Optional<QuizStat> findByAttemptId(Long attemptId);

    boolean existsByAttemptId(Long attemptId);

    // Student stats
    @Query("SELECT COUNT(q) FROM QuizStat q WHERE q.studentId = :studentId")
    long countByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizStat q WHERE q.studentId = :studentId")
    double avgScoreByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COALESCE(AVG(CASE WHEN q.passed = true THEN 1.0 ELSE 0.0 END), 0.0) FROM QuizStat q WHERE q.studentId = :studentId")
    double passRateByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT q FROM QuizStat q WHERE q.studentId = :studentId ORDER BY q.submittedAt DESC")
    List<QuizStat> findByStudentIdOrderBySubmittedAtDesc(@Param("studentId") Long studentId);

    @Query("SELECT DISTINCT q.courseId FROM QuizStat q WHERE q.studentId = :studentId")
    List<Long> findDistinctCourseIdsByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(q) FROM QuizStat q WHERE q.studentId = :studentId AND q.courseId = :courseId")
    long countByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizStat q WHERE q.studentId = :studentId AND q.courseId = :courseId")
    double avgScoreByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("SELECT COALESCE(AVG(CASE WHEN q.passed = true THEN 1.0 ELSE 0.0 END), 0.0) FROM QuizStat q WHERE q.studentId = :studentId AND q.courseId = :courseId")
    double passRateByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    // Course stats
    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizStat q WHERE q.courseId = :courseId")
    double avgScoreByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COALESCE(AVG(CASE WHEN q.passed = true THEN 1.0 ELSE 0.0 END), 0.0) FROM QuizStat q WHERE q.courseId = :courseId")
    double passRateByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COUNT(q) FROM QuizStat q WHERE q.courseId = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT DISTINCT q.studentId FROM QuizStat q WHERE q.courseId = :courseId")
    List<Long> findDistinctStudentIdsByCourseId(@Param("courseId") Long courseId);

    // Dashboard
    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizStat q")
    double avgScoreAll();

    @Query("SELECT COALESCE(AVG(CASE WHEN q.passed = true THEN 1.0 ELSE 0.0 END), 0.0) FROM QuizStat q")
    double passRateAll();

    // Weekly
    @Query("SELECT COUNT(q) FROM QuizStat q WHERE q.submittedAt >= :start AND q.submittedAt < :end")
    long countInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(AVG(q.score), 0.0) FROM QuizStat q WHERE q.submittedAt >= :start AND q.submittedAt < :end")
    double avgScoreInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(AVG(CASE WHEN q.passed = true THEN 1.0 ELSE 0.0 END), 0.0) FROM QuizStat q WHERE q.submittedAt >= :start AND q.submittedAt < :end")
    double passRateInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
