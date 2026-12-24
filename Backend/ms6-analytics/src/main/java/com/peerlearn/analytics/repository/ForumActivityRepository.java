package com.peerlearn.analytics.repository;

import com.peerlearn.analytics.entity.ForumActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ForumActivityRepository extends JpaRepository<ForumActivity, Long> {

    boolean existsByPostId(String postId);

    @Query("SELECT DISTINCT f.courseId FROM ForumActivity f WHERE f.authorId = :authorId")
    List<Long> findDistinctCourseIdsByAuthorId(@Param("authorId") Long authorId);

    @Query("SELECT DISTINCT f.authorId FROM ForumActivity f WHERE f.courseId = :courseId")
    List<Long> findDistinctAuthorIdsByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COUNT(f) FROM ForumActivity f WHERE f.authorId = :authorId")
    long countByAuthorId(@Param("authorId") Long authorId);

    @Query("SELECT COUNT(f) FROM ForumActivity f WHERE f.courseId = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT COUNT(f) FROM ForumActivity f WHERE f.authorId = :authorId AND f.courseId = :courseId")
    long countByAuthorIdAndCourseId(@Param("authorId") Long authorId, @Param("courseId") Long courseId);

    @Query("SELECT COUNT(f) FROM ForumActivity f")
    long countAll();

    @Query("SELECT COUNT(f) FROM ForumActivity f WHERE f.createdAt >= :start AND f.createdAt < :end")
    long countInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
