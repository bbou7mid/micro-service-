package com.peerlearn.forum.dto.event;

public record CourseCreatedEvent(Long courseId, String title, Long moduleId) {}
