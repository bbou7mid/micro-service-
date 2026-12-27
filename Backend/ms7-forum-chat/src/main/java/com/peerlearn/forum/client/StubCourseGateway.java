package com.peerlearn.forum.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Stub implementation for standalone mode.
 * Always returns true (course exists).
 */
@Component
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "standalone", matchIfMissing = true)
public class StubCourseGateway implements CourseGateway {

    @Override
    public boolean courseExists(Long courseId) {
        return true;
    }

    @Override
    public boolean courseExists(Long courseId, String authorization) {
        return true;
    }
}
