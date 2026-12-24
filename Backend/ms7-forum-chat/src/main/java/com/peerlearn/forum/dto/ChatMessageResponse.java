package com.peerlearn.forum.dto;

import java.time.LocalDateTime;

public record ChatMessageResponse(String id, Long courseId, Long senderId, String content, LocalDateTime sentAt) {
}
