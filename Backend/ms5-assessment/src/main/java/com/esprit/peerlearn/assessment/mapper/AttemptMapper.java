package com.esprit.peerlearn.assessment.mapper;

import com.esprit.peerlearn.assessment.dto.AttemptResponse;
import com.esprit.peerlearn.assessment.dto.AttemptResultResponse;
import com.esprit.peerlearn.assessment.entity.Attempt;
import org.springframework.stereotype.Component;

@Component
public class AttemptMapper {

    public AttemptResponse toResponse(Attempt attempt) {
        return new AttemptResponse(
            attempt.getId(),
            attempt.getQuiz().getId(),
            attempt.getStudentId(),
            attempt.getScore(),
            attempt.getPassed(),
            attempt.getCorrectAnswers(),
            attempt.getTotalQuestions(),
            attempt.getSubmittedAt()
        );
    }

    public AttemptResultResponse toResultResponse(Attempt attempt) {
        return new AttemptResultResponse(
            attempt.getId(),
            attempt.getQuiz().getId(),
            attempt.getQuiz().getTitle(),
            attempt.getQuiz().getCourseId(),
            attempt.getScore(),
            attempt.getPassed(),
            attempt.getSubmittedAt()
        );
    }
}
