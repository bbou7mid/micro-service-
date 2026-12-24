package com.peerlearn.analytics.service;

import com.peerlearn.analytics.dto.event.PostCreatedEvent;
import com.peerlearn.analytics.dto.event.QuizSubmittedEvent;
import com.peerlearn.analytics.dto.event.SessionCompletedEvent;
import com.peerlearn.analytics.dto.event.SessionRatedEvent;
import com.peerlearn.analytics.repository.ForumActivityRepository;
import com.peerlearn.analytics.repository.IndicatorRepository;
import com.peerlearn.analytics.repository.QuizStatRepository;
import com.peerlearn.analytics.repository.SessionStatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

/**
 * Generates realistic demo data for the dev profile.
 */
@Service
@Profile("dev")
public class DevSeedService {

    private static final Logger log = LoggerFactory.getLogger(DevSeedService.class);

    private final EventIngestionService ingestionService;
    private final SessionStatRepository sessionRepo;
    private final QuizStatRepository quizRepo;
    private final ForumActivityRepository forumRepo;
    private final IndicatorRepository indicatorRepo;

    @Value("${analytics.seed.enabled:true}")
    private boolean seedEnabled;

    public DevSeedService(EventIngestionService ingestionService,
                          SessionStatRepository sessionRepo,
                          QuizStatRepository quizRepo,
                          ForumActivityRepository forumRepo,
                          IndicatorRepository indicatorRepo) {
        this.ingestionService = ingestionService;
        this.sessionRepo = sessionRepo;
        this.quizRepo = quizRepo;
        this.forumRepo = forumRepo;
        this.indicatorRepo = indicatorRepo;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedOnStartup() {
        if (!seedEnabled) {
            log.info("Auto-seed disabled (analytics.seed.enabled=false).");
            return;
        }
        if (sessionRepo.count() == 0 && quizRepo.count() == 0 && forumRepo.count() == 0) {
            log.info("Database is empty in dev profile — running initial seed...");
            seed();
        } else {
            log.info("Database already contains data — skipping auto-seed.");
        }
    }

    @Transactional
    public void reset() {
        indicatorRepo.deleteAllInBatch();
        sessionRepo.deleteAllInBatch();
        quizRepo.deleteAllInBatch();
        forumRepo.deleteAllInBatch();
        log.info("All analytics tables cleared.");
    }

    @Transactional
    public Map<String, Object> seed() {
        reset();

        Random rng = new Random(42L);
        LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);

        // 4 tutors: 201..204
        long[] tutors = {201L, 202L, 203L, 204L};
        // 5 courses: 1..5
        long[] courses = {1L, 2L, 3L, 4L, 5L};
        // 8 students: 101..108
        long[] students = {101L, 102L, 103L, 104L, 105L, 106L, 107L, 108L};

        // ~40 sessions across the last 21 days (including current week)
        int sessionCount = 40;
        for (int i = 1; i <= sessionCount; i++) {
            long sessionId = i;
            long tutorId = tutors[i % tutors.length];
            long studentId = students[i % students.length];
            long courseId = courses[i % courses.length];
            int duration = 30 + (i % 4) * 15; // 30, 45, 60, 75 min
            int daysAgo = (i * 20) / sessionCount; // spread over 0..20 days
            LocalDateTime completedAt = now.minusDays(daysAgo).minusHours(rng.nextInt(8));

            ingestionService.handleSessionCompleted(
                    new SessionCompletedEvent(sessionId, tutorId, studentId, courseId, duration, completedAt)
            );

            // Rate ~35 of the 40 sessions, giving tutor 201 higher ratings
            if (i % 8 != 0) {
                int rating;
                if (tutorId == 201L) {
                    rating = 5;
                } else if (tutorId == 202L) {
                    rating = 4 + (i % 2); // 4 or 5
                } else if (tutorId == 203L) {
                    rating = 3 + (i % 3); // 3..5
                } else {
                    rating = 3 + (i % 2); // 3 or 4
                }
                ingestionService.handleSessionRated(
                        new SessionRatedEvent(sessionId, tutorId, rating, completedAt.plusMinutes(30))
                );
            }
        }

        // ~50 quiz attempts
        int quizCount = 50;
        for (int i = 1; i <= quizCount; i++) {
            long attemptId = i;
            long quizId = 10L + (i % 5);
            long studentId = students[i % students.length];
            long courseId = courses[i % courses.length];
            // Create upward trend for student 101
            double score;
            if (studentId == 101L) {
                score = Math.min(98.0, 55.0 + (i / (double) quizCount) * 40.0);
            } else {
                score = 35.0 + rng.nextInt(65); // 35..99
            }
            score = Math.round(score * 10.0) / 10.0;
            boolean passed = score >= 50.0;
            int daysAgo = (i * 20) / quizCount;
            LocalDateTime submittedAt = now.minusDays(daysAgo).minusHours(rng.nextInt(10));

            ingestionService.handleQuizSubmitted(
                    new QuizSubmittedEvent(attemptId, quizId, studentId, courseId, score, passed, submittedAt)
            );
        }

        // ~25 forum posts
        int postCount = 25;
        for (int i = 1; i <= postCount; i++) {
            String postId = String.format("post-seed-%03d", i);
            long authorId = students[i % students.length];
            long courseId = courses[i % courses.length];
            int daysAgo = (i * 20) / postCount;
            LocalDateTime createdAt = now.minusDays(daysAgo).minusHours(rng.nextInt(12));

            ingestionService.handlePostCreated(
                    new PostCreatedEvent(postId, authorId, courseId, createdAt)
            );
        }

        log.info("Seeded {} sessions, {} quiz attempts, {} forum posts.", sessionCount, quizCount, postCount);
        return Map.of(
                "sessionsSeeded", sessionCount,
                "quizzesSeeded", quizCount,
                "forumPostsSeeded", postCount
        );
    }
}
