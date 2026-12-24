package com.peerlearn.forum.dto;

import java.time.LocalDateTime;

public record QuestionResponse(String id, String title, String content, Long authorId, Long courseId,
                               LocalDateTime createdAt, long answerCount) {
}
