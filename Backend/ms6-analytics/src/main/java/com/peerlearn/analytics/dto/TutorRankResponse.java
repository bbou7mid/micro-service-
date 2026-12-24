package com.peerlearn.analytics.dto;

public record TutorRankResponse(
        Long tutorId,
        long sessionsCompleted,
        double averageRating,
        long ratingCount,
        double score,
        int rank
) {}
