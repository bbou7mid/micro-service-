package com.esprit.peerlearn.assessment.client;

/**
 * Gateway to Course Service (MS3).
 * TO BE REPLACED: Implement with OpenFeign pointing to MS3 course-resource service.
 */
public interface CourseGateway {
    boolean courseExists(Long courseId);
}
