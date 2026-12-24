package com.peerlearn.analytics.service;

import com.peerlearn.analytics.dto.*;
import com.peerlearn.analytics.entity.Indicator;
import com.peerlearn.analytics.entity.IndicatorType;
import com.peerlearn.analytics.entity.QuizStat;
import com.peerlearn.analytics.exception.ResourceNotFoundException;
import com.peerlearn.analytics.mapper.AnalyticsMapper;
import com.peerlearn.analytics.repository.ForumActivityRepository;
import com.peerlearn.analytics.repository.IndicatorRepository;
import com.peerlearn.analytics.repository.QuizStatRepository;
import com.peerlearn.analytics.repository.SessionStatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock private SessionStatRepository sessionRepo;
    @Mock private QuizStatRepository quizRepo;
    @Mock private ForumActivityRepository forumRepo;
    @Mock private IndicatorRepository indicatorRepo;

    private AnalyticsMapper mapper;
    private AnalyticsService service;

    @BeforeEach
    void setUp() {
        mapper = new AnalyticsMapper();
        service = new AnalyticsService(sessionRepo, quizRepo, forumRepo, indicatorRepo, mapper);
    }

    @Test
    void getTopTutors_ranksByFormulaAndBreaksTiesBySessionsCompleted() {
        // Tutor 201: avgRating=4.0, sessions=10 -> 4.0*0.7 + 5.0*0.3 = 2.8 + 1.5 = 4.30
        // Tutor 202: avgRating=4.0, sessions=5  -> 4.0*0.7 + 2.5*0.3 = 2.8 + 0.75 = 3.55
        // Tutor 203: avgRating=5.0, sessions=2  -> 5.0*0.7 + 1.0*0.3 = 3.5 + 0.30 = 3.80
        // Tutor 204: avgRating=5.0, sessions=10 -> 5.0*0.7 + 5.0*0.3 = 5.0
        List<Object[]> rows = List.of(
                new Object[]{202L, 5L, 4.0, 5L},
                new Object[]{203L, 2L, 5.0, 2L},
                new Object[]{201L, 10L, 4.0, 10L},
                new Object[]{204L, 10L, 5.0, 10L}
        );
        when(sessionRepo.findTutorRankingData()).thenReturn(rows);

        List<TutorRankResponse> result = service.getTopTutors(5, null);

        assertThat(result).hasSize(4);
        assertThat(result.get(0).tutorId()).isEqualTo(204L);
        assertThat(result.get(0).score()).isEqualTo(5.0);
        assertThat(result.get(0).rank()).isEqualTo(1);

        assertThat(result.get(1).tutorId()).isEqualTo(201L);
        assertThat(result.get(1).score()).isEqualTo(4.30);
        assertThat(result.get(1).rank()).isEqualTo(2);

        assertThat(result.get(2).tutorId()).isEqualTo(203L);
        assertThat(result.get(2).score()).isEqualTo(3.80);

        assertThat(result.get(3).tutorId()).isEqualTo(202L);
        assertThat(result.get(3).score()).isEqualTo(3.55);
    }

    @Test
    void getTopTutors_tieBreakerOnEqualScoreUsesSessionsCompletedDesc() {
        // Tutor 10: avgRating=4.0, sessions=10 -> 4.30
        // Tutor 11: avgRating=5.0, sessions=5 -> 3.5 + 0.75 = 4.25 (not equal)
        // Equal score example:
        // Tutor 10: avgRating=4.5, sessions=4 -> 4.5*0.7 + (4/10*5)*0.3 = 3.15 + 0.60 = 3.75
        // Tutor 11: avgRating=3.5, sessions=9 -> 3.5*0.7 + (9/10*5)*0.3 = 2.45 + 1.35 = 3.80
        // Tutor 12: avgRating=4.0, sessions=6 -> 4.0*0.7 + (6/10*5)*0.3 = 2.80 + 0.90 = 3.70
        // Exact tie: Tutor A (sessions=10, avg=3.0 -> 2.1+1.5=3.60) vs Tutor B (sessions=2, avg=4.714 -> ~3.60)
        // Even simpler exact tie: Tutor A (sessions=10, avg=4.0 -> 4.30) vs Tutor B (sessions=12, avg=4.0 -> 4.30)
        List<Object[]> rows = List.of(
                new Object[]{10L, 10L, 4.0, 5L},
                new Object[]{11L, 12L, 4.0, 6L}
        );
        when(sessionRepo.findTutorRankingData()).thenReturn(rows);

        List<TutorRankResponse> result = service.getTopTutors(5, null);

        assertThat(result.get(0).tutorId()).isEqualTo(11L); // more sessions wins tie
        assertThat(result.get(1).tutorId()).isEqualTo(10L);
    }

    @Test
    void getTopTutors_rejectsInvalidLimit() {
        assertThatThrownBy(() -> service.getTopTutors(0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getTopTutors(51, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getStudentProgress_computesUpwardTrendCorrectly() {
        Long studentId = 101L;
        when(quizRepo.countByStudentId(studentId)).thenReturn(5L);
        when(sessionRepo.countByStudentId(studentId)).thenReturn(2L);
        when(forumRepo.countByAuthorId(studentId)).thenReturn(1L);
        when(quizRepo.avgScoreByStudentId(studentId)).thenReturn(76.0);
        when(quizRepo.passRateByStudentId(studentId)).thenReturn(0.8);
        when(sessionRepo.sumDurationByStudentId(studentId)).thenReturn(90L);
        when(quizRepo.findDistinctCourseIdsByStudentId(studentId)).thenReturn(List.of(1L));
        when(sessionRepo.findDistinctCourseIdsByStudentId(studentId)).thenReturn(List.of(1L));
        when(forumRepo.findDistinctCourseIdsByAuthorId(studentId)).thenReturn(List.of());

        when(quizRepo.countByStudentIdAndCourseId(studentId, 1L)).thenReturn(5L);
        when(quizRepo.avgScoreByStudentIdAndCourseId(studentId, 1L)).thenReturn(76.0);
        when(quizRepo.passRateByStudentIdAndCourseId(studentId, 1L)).thenReturn(0.8);
        when(sessionRepo.countByStudentIdAndCourseId(studentId, 1L)).thenReturn(2L);
        when(sessionRepo.sumDurationByStudentIdAndCourseId(studentId, 1L)).thenReturn(90L);
        when(forumRepo.countByAuthorIdAndCourseId(studentId, 1L)).thenReturn(1L);

        // Ordered desc: recent 3 = [90, 85, 85] (avg 86.67), previous 2 = [60, 60] (avg 60.0)
        List<QuizStat> quizzes = List.of(
                quiz(90.0), quiz(85.0), quiz(85.0), quiz(60.0), quiz(60.0)
        );
        when(quizRepo.findByStudentIdOrderBySubmittedAtDesc(studentId)).thenReturn(quizzes);

        StudentProgressResponse resp = service.getStudentProgress(studentId);

        assertThat(resp.trend().direction()).isEqualTo("UP");
        assertThat(resp.trend().recentAvgScore()).isEqualTo(86.67);
        assertThat(resp.trend().previousAvgScore()).isEqualTo(60.0);
        assertThat(resp.passRate()).isEqualTo(80.0);
        assertThat(resp.courseSummaries()).hasSize(1);
    }

    @Test
    void getStudentProgress_throwsNotFoundWhenNoData() {
        when(quizRepo.countByStudentId(999L)).thenReturn(0L);
        when(sessionRepo.countByStudentId(999L)).thenReturn(0L);
        when(forumRepo.countByAuthorId(999L)).thenReturn(0L);

        assertThatThrownBy(() -> service.getStudentProgress(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getWeeklyReport_computesMondayToSundayWindow() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        LocalDateTime monStart = monday.atStartOfDay();
        LocalDateTime sunEndExcl = monday.plusDays(7).atStartOfDay();

        when(sessionRepo.findCompletedInRange(monStart, sunEndExcl)).thenReturn(List.of(
                new Object[]{LocalDateTime.of(2026, 11, 23, 10, 0), 1L},
                new Object[]{LocalDateTime.of(2026, 11, 25, 14, 0), 1L},
                new Object[]{LocalDateTime.of(2026, 11, 29, 18, 0), 2L}
        ));
        when(quizRepo.countInRange(monStart, sunEndExcl)).thenReturn(4L);
        when(quizRepo.avgScoreInRange(monStart, sunEndExcl)).thenReturn(75.0);
        when(quizRepo.passRateInRange(monStart, sunEndExcl)).thenReturn(0.75);
        when(forumRepo.countInRange(monStart, sunEndExcl)).thenReturn(2L);
        when(sessionRepo.findTutorRankingInRange(monStart, sunEndExcl))
                .thenReturn(List.<Object[]>of(new Object[]{201L, 3L, 4.8, 3L}));

        WeeklyReportResponse report = service.getWeeklyReport(monday);

        assertThat(report.weekStart()).isEqualTo(monday);
        assertThat(report.weekEnd()).isEqualTo(LocalDate.of(2026, 11, 29));
        assertThat(report.sessionsCompleted()).isEqualTo(3L);
        assertThat(report.sessionsByDay().get("MONDAY")).isEqualTo(1L);
        assertThat(report.sessionsByDay().get("WEDNESDAY")).isEqualTo(1L);
        assertThat(report.sessionsByDay().get("SUNDAY")).isEqualTo(1L);
        assertThat(report.sessionsByDay().get("TUESDAY")).isEqualTo(0L);
        assertThat(report.bestTutor().tutorId()).isEqualTo(201L);
    }

    @Test
    void getWeeklyReport_defaultsToCurrentMondayWhenNull() {
        LocalDate expectedMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        when(sessionRepo.findCompletedInRange(any(), any())).thenReturn(List.of());
        when(quizRepo.countInRange(any(), any())).thenReturn(0L);
        when(forumRepo.countInRange(any(), any())).thenReturn(0L);
        when(sessionRepo.findTutorRankingInRange(any(), any())).thenReturn(List.of());

        WeeklyReportResponse report = service.getWeeklyReport(null);

        assertThat(report.weekStart()).isEqualTo(expectedMonday);
        assertThat(report.weekEnd()).isEqualTo(expectedMonday.plusDays(6));
        assertThat(report.bestTutor()).isNull();
    }

    @Test
    void getDashboard_persistsIndicators() {
        when(sessionRepo.countAllCompleted()).thenReturn(10L);
        when(sessionRepo.countDistinctTutors()).thenReturn(2L);
        when(sessionRepo.countDistinctStudents()).thenReturn(5L);
        when(quizRepo.avgScoreAll()).thenReturn(80.0);
        when(quizRepo.passRateAll()).thenReturn(0.9);
        when(forumRepo.countAll()).thenReturn(4L);
        when(sessionRepo.countCompletedGroupByCourse()).thenReturn(List.<Object[]>of(new Object[]{1L, 10L}));
        when(sessionRepo.findTutorRankingData()).thenReturn(List.<Object[]>of(new Object[]{201L, 10L, 4.5, 8L}));
        when(indicatorRepo.findByTypeAndRefId(any(), any())).thenReturn(Optional.empty());
        when(indicatorRepo.save(any(Indicator.class))).thenAnswer(inv -> inv.getArgument(0));

        DashboardResponse dash = service.getDashboard();

        assertThat(dash.totalSessionsCompleted()).isEqualTo(10L);
        assertThat(dash.top3Tutors()).hasSize(1);
        verify(indicatorRepo, atLeast(6)).save(any(Indicator.class));
    }

    private QuizStat quiz(double score) {
        QuizStat q = new QuizStat();
        q.setScore(score);
        q.setPassed(score >= 50.0);
        return q;
    }
}
