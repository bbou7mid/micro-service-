package com.esprit.peerlearn.assessment.repository;

import com.esprit.peerlearn.assessment.entity.KnownCourse;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnownCourseRepository extends JpaRepository<KnownCourse, Long> {
}
