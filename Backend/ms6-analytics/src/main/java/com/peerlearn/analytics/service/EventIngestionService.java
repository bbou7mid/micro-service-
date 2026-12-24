package com.peerlearn.analytics.service;

import com.peerlearn.analytics.dto.event.*;
import com.peerlearn.analytics.entity.ForumActivity;
import com.peerlearn.analytics.entity.QuizStat;
import com.peerlearn.analytics.entity.SessionStat;
import com.peerlearn.analytics.repository.ForumActivityRepository;
import com.peerlearn.analytics.repository.QuizStatRepository;
import com.peerlearn.analytics.repository.SessionStatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core ingestion service. Handles event idempotency and merge logic.
 * Called by both RabbitMQ listeners and DEV REST endpoints.
 */
@Service
public class EventIngestionService {

    private static final Logger log = LoggerFactory.getLogger(EventIngestionService.class);

    private final SessionStatRepository sessionRepo;
    private final QuizStatRepository quizRepo;
    private final ForumActivityRepository forumRepo;

    public EventIngestionService(SessionStatRepository sessionRepo,
                                  QuizStatRepository quizRepo,
                                  ForumActivityRepository forumRepo) {
        this.sessionRepo = sessionRepo;
        this.quizRepo = quizRepo;
        this.forumRepo = forumRepo;
    }

    @Transactional
    public void handleSessionCompleted(SessionCompletedEvent event) {
        if (event.sessionId() == null || event.tutorId() == null
                || event.studentId() == null || event.courseId() == null) {
            log.warn("SessionCompleted: missing required fields, discarding. event={}", event);
            return;
        }
        sessionRepo.findBySessionId(event.sessionId()).ifPresentOrElse(
                existing -> {
                    // Merge: update missing fields but keep rating if already set
                    if (existing.getCompletedAt() == null) {
                        existing.setTutorId(event.tutorId());
                        existing.setStudentId(event.studentId());
                        existing.setCourseId(event.courseId());
                        existing.setDurationMin(event.durationMin());
                        existing.setCompletedAt(event.completedAt());
                        sessionRepo.save(existing);
                        log.info("SessionCompleted: merged into existing row for sessionId={}", event.sessionId());
                    } else {
                        log.info("SessionCompleted: duplicate ignored for sessionId={}", event.sessionId());
                    }
                },
                () -> {
                    SessionStat stat = new SessionStat();
                    stat.setSessionId(event.sessionId());
                    stat.setTutorId(event.tutorId());
                    stat.setStudentId(event.studentId());
                    stat.setCourseId(event.courseId());
                    stat.setDurationMin(event.durationMin());
                    stat.setCompletedAt(event.completedAt());
                    sessionRepo.save(stat);
                    log.info("SessionCompleted: saved sessionId={}", event.sessionId());
                }
        );
    }

    @Transactional
    public void handleSessionRated(SessionRatedEvent event) {
        if (event.sessionId() == null || event.rating() == null) {
            log.warn("SessionRated: missing required fields, discarding. event={}", event);
            return;
        }
        if (event.rating() < 1 || event.rating() > 5) {
            log.warn("SessionRated: rating {} out of 1-5, discarding.", event.rating());
            return;
        }
        sessionRepo.findBySessionId(event.sessionId()).ifPresentOrElse(
                existing -> {
                    existing.setRating(event.rating());
                    if (event.tutorId() != null && existing.getTutorId() == null) {
                        existing.setTutorId(event.tutorId());
                    }
                    sessionRepo.save(existing);
                    log.info("SessionRated: rating set to {} for sessionId={}", event.rating(), event.sessionId());
                },
                () -> {
                    // SessionRated arrived before SessionCompleted: create partial row
                    SessionStat stat = new SessionStat();
                    stat.setSessionId(event.sessionId());
                    stat.setTutorId(event.tutorId() != null ? event.tutorId() : 0L);
                    stat.setStudentId(0L); // placeholder, to be filled by SessionCompleted
                    stat.setCourseId(0L);  // placeholder
                    stat.setRating(event.rating());
                    sessionRepo.save(stat);
                    log.info("SessionRated: pre-created row for sessionId={} (SessionCompleted not yet received)", event.sessionId());
                }
        );
    }

    @Transactional
    public void handleQuizSubmitted(QuizSubmittedEvent event) {
        if (event.attemptId() == null || event.studentId() == null
                || event.courseId() == null || event.quizId() == null) {
            log.warn("QuizSubmitted: missing required fields, discarding. event={}", event);
            return;
        }
        if (event.score() < 0 || event.score() > 100) {
            log.warn("QuizSubmitted: score {} out of 0-100, discarding.", event.score());
            return;
        }
        if (quizRepo.existsByAttemptId(event.attemptId())) {
            log.info("QuizSubmitted: duplicate ignored for attemptId={}", event.attemptId());
            return;
        }
        QuizStat stat = new QuizStat();
        stat.setAttemptId(event.attemptId());
        stat.setQuizId(event.quizId());
        stat.setStudentId(event.studentId());
        stat.setCourseId(event.courseId());
        stat.setScore(event.score());
        stat.setPassed(Boolean.TRUE.equals(event.passed()));
        stat.setSubmittedAt(event.submittedAt());
        quizRepo.save(stat);
        log.info("QuizSubmitted: saved attemptId={}", event.attemptId());
    }

    @Transactional
    public void handlePostCreated(PostCreatedEvent event) {
        if (event.postId() == null || event.postId().isBlank()
                || event.authorId() == null || event.courseId() == null) {
            log.warn("PostCreated: missing required fields, discarding. event={}", event);
            return;
        }
        if (forumRepo.existsByPostId(event.postId())) {
            log.info("PostCreated: duplicate ignored for postId={}", event.postId());
            return;
        }
        ForumActivity fa = new ForumActivity();
        fa.setPostId(event.postId());
        fa.setAuthorId(event.authorId());
        fa.setCourseId(event.courseId());
        fa.setCreatedAt(event.createdAt() != null ? event.createdAt() : java.time.LocalDateTime.now());
        forumRepo.save(fa);
        log.info("PostCreated: saved postId={}", event.postId());
    }
}
