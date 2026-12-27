package com.peerlearn.forum.client;

/** Verifie l'existence d'un cours : FeignCourseGateway (MS3) ou StubCourseGateway (MS7 seul). */
public interface CourseGateway {
    boolean courseExists(Long courseId);

    /** Pour le chat : un message STOMP n'est pas une requete HTTP, le jeton est donc donne ici. */
    boolean courseExists(Long courseId, String authorization);
}
