package com.peerlearn.profile.dto;

public record ReputationResponse(Long profileId, String fullName, double rating, int ratingCount) {
}
