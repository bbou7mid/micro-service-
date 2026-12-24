package com.peerlearn.profile.dto;

import java.time.LocalTime;

public record AvailabilityResponse(Long id, String dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
