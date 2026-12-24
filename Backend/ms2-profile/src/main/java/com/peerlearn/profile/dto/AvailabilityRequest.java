package com.peerlearn.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/** dayOfWeek : MONDAY..SUNDAY ; heures au format ISO (ex. "14:00"). */
public record AvailabilityRequest(
        @NotBlank String dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime) {
}
