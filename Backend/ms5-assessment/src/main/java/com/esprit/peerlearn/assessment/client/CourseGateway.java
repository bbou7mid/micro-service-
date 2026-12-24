package com.esprit.peerlearn.assessment.client;

/** Verifie l'existence d'un cours : FeignCourseGateway (MS3) ou StubCourseGateway (MS5 seul). */
public interface CourseGateway {
    boolean courseExists(Long courseId);
}
