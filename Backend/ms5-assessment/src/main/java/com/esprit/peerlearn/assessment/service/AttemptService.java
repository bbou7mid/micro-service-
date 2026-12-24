package com.esprit.peerlearn.assessment.service;

import com.esprit.peerlearn.assessment.dto.*;
import com.esprit.peerlearn.assessment.entity.Attempt;
import com.esprit.peerlearn.assessment.entity.Question;
import com.esprit.peerlearn.assessment.entity.Quiz;
import com.esprit.peerlearn.assessment.entity.QuizStart;
import com.esprit.peerlearn.assessment.repository.QuizStartRepository;
import com.esprit.peerlearn.assessment.exception.BadRequestException;
import com.esprit.peerlearn.assessment.exception.ConflictException;
import com.esprit.peerlearn.assessment.exception.ResourceNotFoundException;
import com.esprit.peerlearn.assessment.mapper.AttemptMapper;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import com.esprit.peerlearn.assessment.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttemptService {

    private final AttemptRepository attemptRepository;
    private final QuizRepository quizRepository;
    private final AttemptMapper attemptMapper;
    private final QuizStartRepository quizStartRepository;

    @Value("${app.assessment.pass-threshold:50}")
    private int passThreshold;

    @Value("${app.assessment.time-tolerance-seconds:10}")
    private int timeToleranceSeconds;

    @Transactional
    public AttemptResponse submitAttempt(Long quizId, SubmitAttemptRequest request) {

        // Load quiz with questions
        Quiz quiz = quizRepository.findByIdWithQuestions(quizId);
        if (quiz == null) {
            throw new ResourceNotFoundException("Quiz not found");
        }

        // Check for duplicate attempt BEFORE validation
        if (attemptRepository.existsByStudentIdAndQuizId(request.studentId(), quizId)) {
            throw new ConflictException("Student has already attempted this quiz");
        }

        // Validate question IDs
        Map<Long, Question> questionMap = quiz.getQuestions().stream()
            .collect(Collectors.toMap(Question::getId, q -> q));

        for (AnswerRequest answer : request.answers()) {
            if (!questionMap.containsKey(answer.questionId())) {
                throw new BadRequestException("Invalid questionId: " + answer.questionId());
            }
        }

        LocalDateTime startedAt = quizStartRepository.findByStudentIdAndQuizId(request.studentId(), quizId)
            .map(QuizStart::getStartedAt)
            .orElseThrow(() -> new ConflictException("Open the quiz before submitting it"));

        // Check time limit
        long elapsedSeconds = java.time.Duration.between(startedAt, LocalDateTime.now()).getSeconds();
        long allowedSeconds = quiz.getDurationMin() * 60L + timeToleranceSeconds;
        
        if (elapsedSeconds > allowedSeconds) {
            throw new ConflictException("Time limit exceeded");
        }

        if (request.answers().stream().map(AnswerRequest::questionId).distinct().count() != request.answers().size()) {
            throw new BadRequestException("Duplicate questionId in answers");
        }

        // Grade the attempt
        Map<Long, String> answerMap = request.answers().stream()
            .collect(Collectors.toMap(AnswerRequest::questionId, a -> a.answer() != null ? a.answer() : ""));

        int correctCount = 0;
        for (Question question : quiz.getQuestions()) {
            String studentAnswer = answerMap.getOrDefault(question.getId(), "");
            if (isCorrect(studentAnswer, question.getCorrectAnswer())) {
                correctCount++;
            }
        }

        int totalQuestions = quiz.getQuestions().size();
        double score = roundScore((double) correctCount / totalQuestions * 100.0);
        boolean passed = score >= passThreshold;

        // Save attempt
        Attempt attempt = Attempt.builder()
            .studentId(request.studentId())
            .quiz(quiz)
            .score(score)
            .passed(passed)
            .correctAnswers(correctCount)
            .totalQuestions(totalQuestions)
            .startedAt(startedAt)
            .eventSent(false)
            .build();

        try {
            attempt = attemptRepository.save(attempt);
        } catch (DataIntegrityViolationException e) {
            // Race condition: another thread saved between check and save
            throw new ConflictException("Student has already attempted this quiz");
        }


        return attemptMapper.toResponse(attempt);
    }

    /** La premiere ouverture fixe le debut du chronometre. Renvoie les secondes restantes.
     *  Sans @Transactional : une seule connexion a la fois. */
    public long startQuiz(Long quizId, Long studentId, int durationMin) {
        LocalDateTime startedAt = quizStartRepository.findByStudentIdAndQuizId(studentId, quizId)
            .map(QuizStart::getStartedAt)
            .orElseGet(() -> saveStart(quizId, studentId));
        long elapsed = java.time.Duration.between(startedAt, LocalDateTime.now()).getSeconds();
        return Math.max(0, durationMin * 60L - elapsed);
    }

    private LocalDateTime saveStart(Long quizId, Long studentId) {
        LocalDateTime now = LocalDateTime.now();
        try {
            quizStartRepository.save(new QuizStart(null, studentId, quizId, now));
        } catch (DataIntegrityViolationException e) {
            // deux ouvertures simultanees : la premiere vient de fixer le depart
        }
        return now;
    }

    @Transactional(readOnly = true)
    public StudentResultsResponse getStudentResults(Long studentId) {
        List<Attempt> attempts = attemptRepository.findAllByStudentIdOrderBySubmittedAtDesc(studentId);
        
        if (attempts.isEmpty()) {
            throw new ResourceNotFoundException("No results found for student");
        }

        double averageScore = attempts.stream()
            .mapToDouble(Attempt::getScore)
            .average()
            .orElse(0.0);

        List<AttemptResultResponse> results = attempts.stream()
            .map(attemptMapper::toResultResponse)
            .collect(Collectors.toList());

        return new StudentResultsResponse(
            studentId,
            attempts.size(),
            roundScore(averageScore),
            results
        );
    }

    private boolean isCorrect(String studentAnswer, String correctAnswer) {
        return normalize(studentAnswer).equals(normalize(correctAnswer));
    }

    private String normalize(String answer) {
        return answer == null ? "" : answer.trim().toLowerCase();
    }

    private double roundScore(double score) {
        return BigDecimal.valueOf(score)
            .setScale(2, RoundingMode.HALF_UP)
            .doubleValue();
    }
}
