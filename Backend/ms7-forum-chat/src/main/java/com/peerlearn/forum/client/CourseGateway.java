package com.peerlearn.forum.client;

/** Verifie l'existence d'un cours : FeignCourseGateway (MS3) ou StubCourseGateway (MS7 seul). */
public interface CourseGateway {
    boolean courseExists(Long courseId);
}
