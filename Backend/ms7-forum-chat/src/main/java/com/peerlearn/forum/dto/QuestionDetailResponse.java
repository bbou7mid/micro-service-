package com.peerlearn.forum.dto;

import java.util.List;

public record QuestionDetailResponse(QuestionResponse question, List<AnswerResponse> answers) {
}
