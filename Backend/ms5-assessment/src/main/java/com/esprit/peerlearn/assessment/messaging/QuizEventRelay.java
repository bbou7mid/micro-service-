package com.esprit.peerlearn.assessment.messaging;

import com.esprit.peerlearn.assessment.dto.event.QuizSubmittedEvent;

import com.esprit.peerlearn.assessment.entity.Attempt;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Envoie les QuizSubmitted enregistres en base et recommence tant que le
 * broker ne les a pas confirmes. MS6 ignore les doublons (meme attemptId).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuizEventRelay {

    private final AttemptRepository attemptRepository;
    private final QuizEventPublisher publisher;

    @Scheduled(fixedDelayString = "${app.events.relay-delay-ms:5000}")
    public void relay() {
        for (Attempt a : attemptRepository.findUnsentEvents()) {
            try {
                publisher.publish(new QuizSubmittedEvent(a.getId(), a.getQuiz().getId(), a.getQuiz().getCourseId(),
                    a.getStudentId(), a.getScore(), a.getPassed(), a.getSubmittedAt()));
            } catch (RuntimeException e) {
                log.warn("QuizSubmitted not delivered for attempt {}, will retry: {}", a.getId(), e.getMessage());
                return;
            }
            a.setEventSent(true);
            attemptRepository.save(a);
        }
    }
}
