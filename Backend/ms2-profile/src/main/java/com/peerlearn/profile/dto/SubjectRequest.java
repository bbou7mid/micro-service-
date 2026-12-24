package com.peerlearn.profile.dto;

import com.peerlearn.profile.model.SubjectType;
import jakarta.validation.constraints.NotNull;

public record SubjectRequest(
        @NotNull Long courseId,
        @NotNull SubjectType type) {
}
