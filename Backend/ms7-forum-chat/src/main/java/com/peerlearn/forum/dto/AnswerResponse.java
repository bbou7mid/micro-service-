package com.peerlearn.forum.dto;

import java.time.LocalDateTime;

public record AnswerResponse(String id, String questionId, String content, Long authorId,
                             LocalDateTime createdAt, boolean accepted, int votes) {
}
