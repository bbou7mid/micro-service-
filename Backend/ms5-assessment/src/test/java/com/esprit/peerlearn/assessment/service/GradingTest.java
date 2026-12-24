package com.esprit.peerlearn.assessment.service;

import com.esprit.peerlearn.assessment.dto.AnswerRequest;
import com.esprit.peerlearn.assessment.dto.AttemptResponse;
import com.esprit.peerlearn.assessment.dto.SubmitAttemptRequest;
import com.esprit.peerlearn.assessment.entity.Difficulty;
import com.esprit.peerlearn.assessment.entity.Question;
import com.esprit.peerlearn.assessment.entity.Quiz;
import com.esprit.peerlearn.assessment.mapper.AttemptMapper;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import com.esprit.peerlearn.assessment.repository.QuizRepository;
import com.esprit.peerlearn.assessment.entity.QuizStart;
import com.esprit.peerlearn.assessment.repository.QuizStartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GradingTest {

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private AttemptMapper attemptMapper;


    @Mock
    private QuizStartRepository quizStartRepository;

    @InjectMocks
    private AttemptService attemptService;

    private Quiz quiz;

    @BeforeEach
    void setUp() {
        lenient().when(quizStartRepository.findByStudentIdAndQuizId(any(), any()))
            .thenReturn(java.util.Optional.of(new QuizStart(1L, 42L, 1L, LocalDateTime.now().minusMinutes(5))));
        ReflectionTestUtils.setField(attemptService, "passThreshold", 50);
        ReflectionTestUtils.setField(attemptService, "timeToleranceSeconds", 10);

        quiz = Quiz.builder()
            .id(1L)
            .courseId(1L)
            .title("Test Quiz")
            .difficulty(Difficulty.EASY)
            .durationMin(10)
            .build();

        Question q1 = Question.builder()
            .id(1L)
            .text("Question 1")
            .options(Arrays.asList("A", "B", "C"))
            .correctAnswer("A")
            .build();

        Question q2 = Question.builder()
            .id(2L)
            .text("Question 2")
            .options(Arrays.asList("X", "Y", "Z"))
            .correctAnswer("Y")
            .build();

        quiz.addQuestion(q1);
        quiz.addQuestion(q2);
    }

    @Test
    void testGrading_0Percent() {
        when(quizRepository.findByIdWithQuestions(1L)).thenReturn(quiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            Arrays.asList(
                new AnswerRequest(1L, "Wrong1"),
                new AnswerRequest(2L, "Wrong2")
            )
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                1L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(1L, request);

        assertEquals(0.0, response.score());
        assertEquals(0, response.correctAnswers());
        assertFalse(response.passed());
    }

    @Test
    void testGrading_100Percent() {
        when(quizRepository.findByIdWithQuestions(1L)).thenReturn(quiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            Arrays.asList(
                new AnswerRequest(1L, "A"),
                new AnswerRequest(2L, "Y")
            )
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                1L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(1L, request);

        assertEquals(100.0, response.score());
        assertEquals(2, response.correctAnswers());
        assertTrue(response.passed());
    }

    @Test
    void testGrading_Exactly50Percent_Passed() {
        when(quizRepository.findByIdWithQuestions(1L)).thenReturn(quiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            Arrays.asList(
                new AnswerRequest(1L, "A"),
                new AnswerRequest(2L, "Wrong")
            )
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                1L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(1L, request);

        assertEquals(50.0, response.score());
        assertEquals(1, response.correctAnswers());
        assertTrue(response.passed());
    }

    @Test
    void testGrading_4999Percent_NotPassed() {
        // Create a quiz with 10000 questions to get exactly 49.99%
        Quiz largeQuiz = Quiz.builder()
            .id(2L)
            .courseId(1L)
            .title("Large Quiz")
            .difficulty(Difficulty.EASY)
            .durationMin(100)
            .build();

        for (long i = 1; i <= 10000; i++) {
            Question q = Question.builder()
                .id(i)
                .text("Q" + i)
                .options(Arrays.asList("A", "B"))
                .correctAnswer("A")
                .build();
            largeQuiz.addQuestion(q);
        }

        when(quizRepository.findByIdWithQuestions(2L)).thenReturn(largeQuiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        // Answer 4999 correctly, 5001 incorrectly
        List<AnswerRequest> answers = new java.util.ArrayList<>();
        for (long i = 1; i <= 4999; i++) {
            answers.add(new AnswerRequest(i, "A"));
        }
        for (long i = 5000; i <= 10000; i++) {
            answers.add(new AnswerRequest(i, "B"));
        }

        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            answers
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                2L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(2L, request);

        assertEquals(49.99, response.score());
        assertEquals(4999, response.correctAnswers());
        assertFalse(response.passed());
    }

    @Test
    void testGrading_UnansweredQuestionsAreFalse() {
        when(quizRepository.findByIdWithQuestions(1L)).thenReturn(quiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        // Only answer question 1, leave question 2 unanswered
        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            List.of(new AnswerRequest(1L, "A"))
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                1L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(1L, request);

        assertEquals(50.0, response.score());
        assertEquals(1, response.correctAnswers());
        assertEquals(2, response.totalQuestions());
    }

    @Test
    void testGrading_CaseInsensitiveTrimmed() {
        when(quizRepository.findByIdWithQuestions(1L)).thenReturn(quiz);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            Arrays.asList(
                new AnswerRequest(1L, "  a  "),  // Correct with spaces and lowercase
                new AnswerRequest(2L, "Y")
            )
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                1L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(1L, request);

        assertEquals(100.0, response.score());
        assertEquals(2, response.correctAnswers());
    }

    @Test
    void testGrading_RoundingTo2Decimals() {
        Quiz quiz3 = Quiz.builder()
            .id(3L)
            .courseId(1L)
            .title("3 Questions")
            .difficulty(Difficulty.EASY)
            .durationMin(10)
            .build();

        for (long i = 1; i <= 3; i++) {
            Question q = Question.builder()
                .id(i)
                .text("Q" + i)
                .options(Arrays.asList("A", "B"))
                .correctAnswer("A")
                .build();
            quiz3.addQuestion(q);
        }

        when(quizRepository.findByIdWithQuestions(3L)).thenReturn(quiz3);
        when(attemptRepository.existsByStudentIdAndQuizId(any(), any())).thenReturn(false);
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0);
            ReflectionTestUtils.setField(attempt, "id", 1L);
            ReflectionTestUtils.setField(attempt, "submittedAt", LocalDateTime.now());
            return attempt;
        });

        // 1 correct out of 3 = 33.333333...
        SubmitAttemptRequest request = new SubmitAttemptRequest(
            42L,
            Arrays.asList(
                new AnswerRequest(1L, "A"),
                new AnswerRequest(2L, "B"),
                new AnswerRequest(3L, "B")
            )
        );

        when(attemptMapper.toResponse(any())).thenAnswer(inv -> {
            var attempt = inv.getArgument(0, com.esprit.peerlearn.assessment.entity.Attempt.class);
            return new AttemptResponse(
                attempt.getId(),
                3L,
                42L,
                attempt.getScore(),
                attempt.getPassed(),
                attempt.getCorrectAnswers(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt()
            );
        });

        AttemptResponse response = attemptService.submitAttempt(3L, request);

        assertEquals(33.33, response.score());
    }
}
