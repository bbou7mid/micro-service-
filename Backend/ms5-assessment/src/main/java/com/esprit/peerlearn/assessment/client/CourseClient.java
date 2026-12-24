package com.esprit.peerlearn.assessment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "course-resource", url = "${courses.service.url:}")
public interface CourseClient {
    @GetMapping("/api/courses/{id}/exists")
    boolean exists(@PathVariable("id") Long id,
                   @RequestHeader(value = "Authorization", required = false) String authorization);
}
