package com.peerlearn.forum.repository;

import com.peerlearn.forum.document.KnownCourse;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface KnownCourseRepository extends MongoRepository<KnownCourse, Long> {
}
