package com.esprit.peerlearn.assessment.client;

import com.esprit.peerlearn.assessment.exception.ServiceUnavailableException;
import com.esprit.peerlearn.assessment.repository.KnownCourseRepository;
import feign.FeignException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "integrated")
public class FeignCourseGateway implements CourseGateway {

    private final CourseClient client;
    private final KnownCourseRepository knownCourses;
    private final HttpServletRequest request;

    @Override
    public boolean courseExists(Long courseId) {
        try {
            return client.exists(courseId, request.getHeader("Authorization"));
        } catch (FeignException e) {
            // MS3 injoignable : on accepte un cours deja annonce par CourseCreated
            log.warn("Course service call failed: {}", e.getMessage());
            if (knownCourses.existsById(courseId)) {
                return true;
            }
            throw new ServiceUnavailableException("Course service is unavailable");
        }
    }
}
