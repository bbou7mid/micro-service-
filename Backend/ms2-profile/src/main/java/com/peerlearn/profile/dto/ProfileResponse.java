package com.peerlearn.profile.dto;

import java.util.List;

public record ProfileResponse(
        Long id,
        Long accountId,
        String fullName,
        String level,
        double rating,
        int ratingCount,
        List<SubjectResponse> subjects,
        List<AvailabilityResponse> availabilities) {
}
