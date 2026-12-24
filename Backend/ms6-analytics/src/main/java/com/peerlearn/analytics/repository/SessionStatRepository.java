package com.peerlearn.analytics.repository;

import com.peerlearn.analytics.repository.projection.TutorRankRow;
import com.peerlearn.analytics.entity.SessionStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SessionStatRepository extends JpaRepository<SessionStat, Long> {

    Optional<SessionStat> findBySessionId(Long sessionId);

    boolean existsBySessionId(Long sessionId);

    // Student stats
    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.studentId = :studentId")
    long countByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COALESCE(SUM(s.durationMin), 0) FROM SessionStat s WHERE s.studentId = :studentId AND s.completedAt IS NOT NULL")
    long sumDurationByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT DISTINCT s.courseId FROM SessionStat s WHERE s.studentId = :studentId")
    List<Long> findDistinctCourseIdsByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.studentId = :studentId AND s.courseId = :courseId")
    long countByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("SELECT COALESCE(SUM(s.durationMin), 0) FROM SessionStat s WHERE s.studentId = :studentId AND s.courseId = :courseId AND s.completedAt IS NOT NULL")
    long sumDurationByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    // Course stats
    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.courseId = :courseId AND s.completedAt IS NOT NULL")
    long countCompletedByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COUNT(DISTINCT s.studentId) FROM SessionStat s WHERE s.courseId = :courseId")
    long countDistinctStudentsByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT DISTINCT s.studentId FROM SessionStat s WHERE s.courseId = :courseId AND s.completedAt IS NOT NULL")
    List<Long> findDistinctStudentIdsByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COUNT(DISTINCT s.tutorId) FROM SessionStat s WHERE s.courseId = :courseId")
    long countDistinctTutorsByCourseId(@Param("courseId") Long courseId);

    // Dashboard
    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.completedAt IS NOT NULL")
    long countAllCompleted();

    @Query("SELECT COUNT(DISTINCT s.tutorId) FROM SessionStat s")
    long countDistinctTutors();

    @Query("SELECT COUNT(DISTINCT s.studentId) FROM SessionStat s")
    long countDistinctStudents();

    // Sessions per course
    @Query("SELECT s.courseId as courseId, COUNT(s) as sessionCount FROM SessionStat s WHERE s.completedAt IS NOT NULL GROUP BY s.courseId")
    List<Object[]> countCompletedGroupByCourse();

    // Top tutors
    @Query("SELECT s.tutorId as tutorId, " +
           "COUNT(s) as sessionsCompleted, " +
           "AVG(CASE WHEN s.rating IS NOT NULL THEN CAST(s.rating AS double) END) as averageRating, " +
           "COUNT(s.rating) as ratingCount " +
           "FROM SessionStat s " +
           "WHERE s.completedAt IS NOT NULL " +
           "GROUP BY s.tutorId")
    List<Object[]> findTutorRankingData();

    @Query("SELECT s.tutorId as tutorId, " +
           "COUNT(s) as sessionsCompleted, " +
           "AVG(CASE WHEN s.rating IS NOT NULL THEN CAST(s.rating AS double) END) as averageRating, " +
           "COUNT(s.rating) as ratingCount " +
           "FROM SessionStat s " +
           "WHERE s.completedAt IS NOT NULL AND s.courseId = :courseId " +
           "GROUP BY s.tutorId")
    List<Object[]> findTutorRankingDataByCourse(@Param("courseId") Long courseId);

    // Weekly report
    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.completedAt >= :start AND s.completedAt < :end")
    long countCompletedInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT s.completedAt, s.courseId FROM SessionStat s WHERE s.completedAt >= :start AND s.completedAt < :end AND s.completedAt IS NOT NULL")
    List<Object[]> findCompletedInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Best tutor in range
    @Query("SELECT s.tutorId, COUNT(s), AVG(CASE WHEN s.rating IS NOT NULL THEN CAST(s.rating AS double) END), COUNT(s.rating) " +
           "FROM SessionStat s " +
           "WHERE s.completedAt >= :start AND s.completedAt < :end AND s.completedAt IS NOT NULL " +
           "GROUP BY s.tutorId")
    List<Object[]> findTutorRankingInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(s) FROM SessionStat s WHERE s.courseId = :courseId AND s.completedAt IS NOT NULL")
    long countCompletedForCourse(@Param("courseId") Long courseId);
}
