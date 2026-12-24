package com.peerlearn.profile.dto;

import com.peerlearn.profile.model.SubjectType;

public record SubjectResponse(Long id, Long courseId, SubjectType type) {
}
