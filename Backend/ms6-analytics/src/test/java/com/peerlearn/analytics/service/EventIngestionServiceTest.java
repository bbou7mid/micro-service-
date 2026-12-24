package com.peerlearn.analytics.service;

import com.peerlearn.analytics.dto.event.PostCreatedEvent;
import com.peerlearn.analytics.dto.event.QuizSubmittedEvent;
import com.peerlearn.analytics.dto.event.SessionCompletedEvent;
import com.peerlearn.analytics.dto.event.SessionRatedEvent;
import com.peerlearn.analytics.entity.ForumActivity;
import com.peerlearn.analytics.entity.QuizStat;
import com.peerlearn.analytics.entity.SessionStat;
import com.peerlearn.analytics.repository.ForumActivityRepository;
import com.peerlearn.analytics.repository.QuizStatRepository;
import com.peerlearn.analytics.repository.SessionStatRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventIngestionServiceTest {

    @Mock
    private SessionStatRepository sessionRepo;
    @Mock
    private QuizStatRepository quizRepo;
    @Mock
    private ForumActivityRepository forumRepo;

    @InjectMocks
    private EventIngestionService service;

    @Test
    void handleSessionCompleted_savesNewSession() {
        when(sessionRepo.findBySessionId(100L)).thenReturn(Optional.empty());
        var event = new SessionCompletedEvent(100L, 201L, 101L, 1L, 60, LocalDateTime.now());

        service.handleSessionCompleted(event);

        verify(sessionRepo).save(any(SessionStat.class));
    }

    @Test
    void handleSessionCompleted_ignoresDuplicateWhenAlreadyCompleted() {
        SessionStat existing = new SessionStat();
        existing.setSessionId(100L);
        existing.setCompletedAt(LocalDateTime.now().minusHours(1));
        when(sessionRepo.findBySessionId(100L)).thenReturn(Optional.of(existing));

        var event = new SessionCompletedEvent(100L, 201L, 101L, 1L, 60, LocalDateTime.now());
        service.handleSessionCompleted(event);

        verify(sessionRepo, never()).save(any());
    }

    @Test
    void handleSessionRatedBeforeCompleted_createsPartialRowThenMerges() {
        // Step 1: SessionRated arrives first
        when(sessionRepo.findBySessionId(555L)).thenReturn(Optional.empty());
        service.handleSessionRated(new SessionRatedEvent(555L, 201L, 5, LocalDateTime.now()));

        ArgumentCaptor<SessionStat> captor = ArgumentCaptor.forClass(SessionStat.class);
        verify(sessionRepo).save(captor.capture());
        SessionStat partial = captor.getValue();
        assertThat(partial.getRating()).isEqualTo(5);
        assertThat(partial.getCompletedAt()).isNull();

        // Step 2: SessionCompleted arrives later and merges while keeping rating=5
        when(sessionRepo.findBySessionId(555L)).thenReturn(Optional.of(partial));
        LocalDateTime completedAt = LocalDateTime.now();
        service.handleSessionCompleted(new SessionCompletedEvent(555L, 201L, 101L, 2L, 45, completedAt));

        verify(sessionRepo, times(2)).save(partial);
        assertThat(partial.getRating()).isEqualTo(5);
        assertThat(partial.getStudentId()).isEqualTo(101L);
        assertThat(partial.getCourseId()).isEqualTo(2L);
        assertThat(partial.getDurationMin()).isEqualTo(45);
        assertThat(partial.getCompletedAt()).isEqualTo(completedAt);
    }

    @Test
    void handleSessionRated_rejectsOutOfRangeRating() {
        service.handleSessionRated(new SessionRatedEvent(1L, 2L, 6, LocalDateTime.now()));
        service.handleSessionRated(new SessionRatedEvent(1L, 2L, 0, LocalDateTime.now()));
        verifyNoInteractions(sessionRepo);
    }

    @Test
    void handleSessionCompleted_rejectsNullIds() {
        service.handleSessionCompleted(new SessionCompletedEvent(null, 2L, 3L, 4L, 30, LocalDateTime.now()));
        service.handleSessionCompleted(new SessionCompletedEvent(1L, null, 3L, 4L, 30, LocalDateTime.now()));
        verifyNoInteractions(sessionRepo);
    }

    @Test
    void handleQuizSubmitted_idempotentAndRejectsInvalidScore() {
        service.handleQuizSubmitted(new QuizSubmittedEvent(1L, 10L, 101L, 1L, 120.0, true, LocalDateTime.now()));
        service.handleQuizSubmitted(new QuizSubmittedEvent(1L, 10L, 101L, 1L, -5.0, false, LocalDateTime.now()));
        verifyNoInteractions(quizRepo);

        when(quizRepo.existsByAttemptId(1L)).thenReturn(false).thenReturn(true);
        var valid = new QuizSubmittedEvent(1L, 10L, 101L, 1L, 85.0, true, LocalDateTime.now());
        service.handleQuizSubmitted(valid);
        service.handleQuizSubmitted(valid); // duplicate

        verify(quizRepo, times(1)).save(any(QuizStat.class));
    }

    @Test
    void handlePostCreated_idempotentAndRejectsBlankPostId() {
        service.handlePostCreated(new PostCreatedEvent("  ", 101L, 1L, LocalDateTime.now()));
        verifyNoInteractions(forumRepo);

        when(forumRepo.existsByPostId("abc123")).thenReturn(false).thenReturn(true);
        var valid = new PostCreatedEvent("abc123", 101L, 1L, LocalDateTime.now());
        service.handlePostCreated(valid);
        service.handlePostCreated(valid);

        verify(forumRepo, times(1)).save(any(ForumActivity.class));
    }
}
