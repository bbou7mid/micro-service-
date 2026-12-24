package com.peerlearn.analytics.repository;

import com.peerlearn.analytics.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AnalyticsRepositoryTest {

    @Autowired private SessionStatRepository sessionRepo;
    @Autowired private QuizStatRepository quizRepo;
    @Autowired private ForumActivityRepository forumRepo;
    @Autowired private IndicatorRepository indicatorRepo;

    @Test
    void aggregationQueriesReturnExpectedResults() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 25, 12, 0);

        SessionStat s1 = new SessionStat();
        s1.setSessionId(1L); s1.setTutorId(201L); s1.setStudentId(101L); s1.setCourseId(1L);
        s1.setDurationMin(60); s1.setCompletedAt(now); s1.setRating(5);
        sessionRepo.save(s1);

        SessionStat s2 = new SessionStat();
        s2.setSessionId(2L); s2.setTutorId(201L); s2.setStudentId(102L); s2.setCourseId(1L);
        s2.setDurationMin(45); s2.setCompletedAt(now.plusHours(2)); s2.setRating(4);
        sessionRepo.save(s2);

        QuizStat q1 = new QuizStat();
        q1.setAttemptId(10L); q1.setQuizId(1L); q1.setStudentId(101L); q1.setCourseId(1L);
        q1.setScore(80.0); q1.setPassed(true); q1.setSubmittedAt(now);
        quizRepo.save(q1);

        QuizStat q2 = new QuizStat();
        q2.setAttemptId(11L); q2.setQuizId(2L); q2.setStudentId(101L); q2.setCourseId(1L);
        q2.setScore(40.0); q2.setPassed(false); q2.setSubmittedAt(now.plusHours(1));
        quizRepo.save(q2);

        ForumActivity f1 = new ForumActivity();
        f1.setPostId("p1"); f1.setAuthorId(101L); f1.setCourseId(1L); f1.setCreatedAt(now);
        forumRepo.save(f1);

        assertThat(sessionRepo.countAllCompleted()).isEqualTo(2L);
        assertThat(sessionRepo.countDistinctTutorsByCourseId(1L)).isEqualTo(1L);
        assertThat(sessionRepo.findDistinctStudentIdsByCourseId(1L)).containsExactlyInAnyOrder(101L, 102L);
        assertThat(quizRepo.avgScoreByStudentId(101L)).isEqualTo(60.0);
        assertThat(quizRepo.passRateByStudentId(101L)).isEqualTo(0.5);
        assertThat(forumRepo.countByCourseId(1L)).isEqualTo(1L);

        List<Object[]> ranking = sessionRepo.findTutorRankingData();
        assertThat(ranking).hasSize(1);
        assertThat(((Number) ranking.get(0)[0]).longValue()).isEqualTo(201L);
        assertThat(((Number) ranking.get(0)[1]).longValue()).isEqualTo(2L);
        assertThat(((Number) ranking.get(0)[2]).doubleValue()).isEqualTo(4.5);

        Indicator ind = new Indicator(IndicatorType.TOTAL_SESSIONS, 2.0, now, null);
        indicatorRepo.save(ind);
        assertThat(indicatorRepo.findByTypeAndRefId(IndicatorType.TOTAL_SESSIONS, null)).isPresent();
    }
}
