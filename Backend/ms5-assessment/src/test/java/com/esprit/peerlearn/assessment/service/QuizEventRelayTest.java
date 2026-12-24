package com.esprit.peerlearn.assessment.service;

import com.esprit.peerlearn.assessment.entity.Attempt;
import com.esprit.peerlearn.assessment.entity.Quiz;
import com.esprit.peerlearn.assessment.messaging.QuizEventPublisher;
import com.esprit.peerlearn.assessment.messaging.QuizEventRelay;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QuizEventRelayTest {

    private final AttemptRepository repository = mock(AttemptRepository.class);
    private final QuizEventPublisher publisher = mock(QuizEventPublisher.class);
    private final Attempt attempt = Attempt.builder().id(1L).studentId(42L)
        .quiz(Quiz.builder().id(2L).courseId(3L).build()).score(100.0).passed(true).eventSent(false).build();

    @Test
    void keepsEventWhenBrokerIsDown_thenSendsIt() {
        when(repository.findUnsentEvents()).thenReturn(List.of(attempt));
        doThrow(new IllegalStateException("broker down")).doNothing().when(publisher).publish(any());
        QuizEventRelay relay = new QuizEventRelay(repository, publisher);

        relay.relay();
        assertFalse(attempt.getEventSent());
        verify(repository, never()).save(any());

        relay.relay();
        assertTrue(attempt.getEventSent());
        verify(repository).save(attempt);
    }
}
