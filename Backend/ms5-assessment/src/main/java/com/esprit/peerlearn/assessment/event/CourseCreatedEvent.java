package com.esprit.peerlearn.assessment.event;

public record CourseCreatedEvent(Long courseId, String title, Long moduleId) {}
