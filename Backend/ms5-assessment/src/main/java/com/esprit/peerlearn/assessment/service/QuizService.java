package com.esprit.peerlearn.assessment.service;

import com.esprit.peerlearn.assessment.client.CourseGateway;
import com.esprit.peerlearn.assessment.dto.*;
import com.esprit.peerlearn.assessment.entity.Difficulty;
import com.esprit.peerlearn.assessment.entity.Question;
import com.esprit.peerlearn.assessment.entity.Quiz;
import com.esprit.peerlearn.assessment.exception.BadRequestException;
import com.esprit.peerlearn.assessment.exception.ConflictException;
import com.esprit.peerlearn.assessment.exception.ForbiddenException;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import com.esprit.peerlearn.assessment.repository.QuizStartRepository;
import com.esprit.peerlearn.assessment.security.CurrentUser;
import com.esprit.peerlearn.assessment.exception.ResourceNotFoundException;
import com.esprit.peerlearn.assessment.mapper.QuizMapper;
import com.esprit.peerlearn.assessment.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuizMapper quizMapper;
    private final CourseGateway courseGateway;
    private final AttemptRepository attemptRepository;
    private final QuizStartRepository quizStartRepository;

    public QuizResponse createQuiz(CreateQuizRequest request, Long authorId) {
        // Validate questions
        validateQuestions(request.questions());

        // Check if course exists
        if (!courseGateway.courseExists(request.courseId())) {
            throw new BadRequestException("Course not found");
        }

        Quiz quiz = quizMapper.toEntity(request);
        quiz.setCreatedBy(authorId);
        Quiz saved = quizRepository.save(quiz);
        
        return quizMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryResponse> listQuizzes(Long courseId, Difficulty difficulty, int page, Integer size,
                                                 CurrentUser user) {
        if (page < 0 || (size != null && (size < 1 || size > 100))) {
            throw new BadRequestException("page must be >= 0 and size between 1 and 100");
        }
        // sans size : toute la liste, comme avant
        Sort byId = Sort.by("id");
        Pageable pageable = size == null ? Pageable.unpaged(byId) : PageRequest.of(page, size, byId);

        List<Quiz> quizzes;
        if (courseId != null && difficulty != null) {
            quizzes = quizRepository.findAllByCourseIdAndDifficulty(courseId, difficulty, pageable);
        } else if (courseId != null) {
            quizzes = quizRepository.findAllByCourseId(courseId, pageable);
        } else if (difficulty != null) {
            quizzes = quizRepository.findAllByDifficulty(difficulty, pageable);
        } else {
            quizzes = quizRepository.findAll(pageable).getContent();
        }

        Set<Long> answered = attemptRepository.findAnsweredQuizIds();
        return quizzes.stream()
            .map(q -> quizMapper.toSummaryResponse(q, canEdit(q, user), answered.contains(q.getId())))
            .collect(Collectors.toList());
    }

    public QuizResponse updateQuiz(Long id, CreateQuizRequest request, CurrentUser user) {
        Quiz quiz = editableQuiz(id, user);
        validateQuestions(request.questions());
        if (!courseGateway.courseExists(request.courseId())) {
            throw new BadRequestException("Course not found");
        }

        // les questions changent : chaque etudiant devra rouvrir le quiz
        quizStartRepository.deleteByQuizId(id);
        quiz.setCourseId(request.courseId());
        quiz.setTitle(request.title());
        quiz.setDifficulty(request.difficulty());
        quiz.setDurationMin(request.durationMin());
        quiz.getQuestions().clear();
        List.copyOf(quizMapper.toEntity(request).getQuestions()).forEach(quiz::addQuestion);

        return quizMapper.toResponse(quizRepository.saveAndFlush(quiz));
    }

    public void deleteQuiz(Long id, CurrentUser user) {
        Quiz quiz = editableQuiz(id, user);
        quizStartRepository.deleteByQuizId(id);
        quizRepository.delete(quiz);
    }

    private boolean canEdit(Quiz quiz, CurrentUser user) {
        return user.hasRole("ADMIN")
            || user.hasRole("TEACHER") && user.userId() != null && user.userId().equals(quiz.getCreatedBy());
    }

    /** Auteur ou ADMIN, et aucun resultat enregistre. */
    private Quiz editableQuiz(Long id, CurrentUser user) {
        Quiz quiz = quizRepository.findByIdWithQuestions(id);
        if (quiz == null) {
            throw new ResourceNotFoundException("Quiz not found");
        }
        if (!canEdit(quiz, user)) {
            throw new ForbiddenException("Only the author or an ADMIN can change this quiz");
        }
        if (attemptRepository.existsByQuizId(id)) {
            throw new ConflictException("This quiz already has attempts and cannot be changed");
        }
        return quiz;
    }

    @Transactional(readOnly = true)
    public QuizResponse getQuizById(Long id) {
        Quiz quiz = quizRepository.findByIdWithQuestions(id);
        if (quiz == null) {
            throw new ResourceNotFoundException("Quiz not found");
        }
        return quizMapper.toResponse(quiz);
    }

    private void validateQuestions(List<QuestionRequest> questions) {
        for (int i = 0; i < questions.size(); i++) {
            QuestionRequest q = questions.get(i);
            
            // La correction ignore la casse et les espaces : les options doivent rester distinctes ainsi
            Set<String> uniqueOptions = q.options().stream().map(this::normalizeAnswer).collect(Collectors.toSet());
            if (uniqueOptions.size() != q.options().size()) {
                throw new BadRequestException("Question " + (i + 1) + ": options must be distinct");
            }

            // Check if correctAnswer is in options (case-insensitive, trimmed)
            boolean found = q.options().stream()
                .anyMatch(opt -> normalizeAnswer(opt).equals(normalizeAnswer(q.correctAnswer())));
            
            if (!found) {
                throw new BadRequestException("Question " + (i + 1) + ": correctAnswer must be one of the options");
            }
        }
    }

    private String normalizeAnswer(String answer) {
        return answer == null ? "" : answer.trim().toLowerCase();
    }
}
