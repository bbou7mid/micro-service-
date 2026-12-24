package com.peerlearn.analytics.repository.projection;

public interface TutorRankRow {
    Long getTutorId();
    Long getSessionsCompleted();
    Double getAverageRating();
    Long getRatingCount();
}
