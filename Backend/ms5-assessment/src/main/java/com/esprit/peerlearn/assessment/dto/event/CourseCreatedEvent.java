package com.esprit.peerlearn.assessment.dto.event;

public record CourseCreatedEvent(Long courseId, String title, Long moduleId) {}
