package com.esprit.peerlearn.assessment.mapper;

import com.esprit.peerlearn.assessment.dto.*;
import com.esprit.peerlearn.assessment.entity.Question;
import com.esprit.peerlearn.assessment.entity.Quiz;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class QuizMapper {

    public Quiz toEntity(CreateQuizRequest request) {
        Quiz quiz = Quiz.builder()
            .courseId(request.courseId())
            .title(request.title())
            .difficulty(request.difficulty())
            .durationMin(request.durationMin())
            .build();

        request.questions().forEach(q -> {
            Question question = Question.builder()
                .text(q.text())
                .options(q.options())
                .correctAnswer(q.correctAnswer())
                .build();
            quiz.addQuestion(question);
        });

        return quiz;
    }

    public QuizResponse toResponse(Quiz quiz) {
        return new QuizResponse(
            quiz.getId(),
            quiz.getCourseId(),
            quiz.getTitle(),
            quiz.getDifficulty(),
            quiz.getDurationMin(),
            quiz.getCreatedAt(),
            quiz.getQuestions().stream()
                .map(this::toQuestionResponse)
                .collect(Collectors.toList()),
            null
        );
    }

    public QuizSummaryResponse toSummaryResponse(Quiz quiz, boolean canEdit, boolean answered) {
        return new QuizSummaryResponse(
            quiz.getId(),
            quiz.getCourseId(),
            quiz.getTitle(),
            quiz.getDifficulty(),
            quiz.getDurationMin(),
            quiz.getQuestions().size(),
            canEdit,
            answered
        );
    }

    private QuestionResponse toQuestionResponse(Question question) {
        // NEVER include correctAnswer in the response
        return new QuestionResponse(
            question.getId(),
            question.getText(),
            question.getOptions()
        );
    }
}
