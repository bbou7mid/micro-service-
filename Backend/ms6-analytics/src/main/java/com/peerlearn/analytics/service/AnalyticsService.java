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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
public class AnalyticsService {

    private final SessionStatRepository sessionRepo;
    private final QuizStatRepository quizRepo;
    private final ForumActivityRepository forumRepo;
    private final IndicatorRepository indicatorRepo;
    private final AnalyticsMapper mapper;

    public AnalyticsService(SessionStatRepository sessionRepo,
                            QuizStatRepository quizRepo,
                            ForumActivityRepository forumRepo,
                            IndicatorRepository indicatorRepo,
                            AnalyticsMapper mapper) {
        this.sessionRepo = sessionRepo;
        this.quizRepo = quizRepo;
        this.forumRepo = forumRepo;
        this.indicatorRepo = indicatorRepo;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public StudentProgressResponse getStudentProgress(Long studentId) {
        long quizzesTaken = quizRepo.countByStudentId(studentId);
        long sessionCount = sessionRepo.countByStudentId(studentId);
        long forumPosts = forumRepo.countByAuthorId(studentId);

        if (quizzesTaken == 0 && sessionCount == 0 && forumPosts == 0) {
            throw new ResourceNotFoundException("No analytics data found for student id=" + studentId);
        }

        double avgScore = quizzesTaken > 0 ? mapper.round2(quizRepo.avgScoreByStudentId(studentId)) : 0.0;
        double passRate = quizzesTaken > 0 ? mapper.round2(quizRepo.passRateByStudentId(studentId) * 100.0) : 0.0;
        long totalTutoringMinutes = sessionRepo.sumDurationByStudentId(studentId);

        Set<Long> courseIds = new TreeSet<>();
        courseIds.addAll(quizRepo.findDistinctCourseIdsByStudentId(studentId));
        courseIds.addAll(sessionRepo.findDistinctCourseIdsByStudentId(studentId));
        courseIds.addAll(forumRepo.findDistinctCourseIdsByAuthorId(studentId));

        List<StudentProgressResponse.CourseSummary> courseSummaries = new ArrayList<>();
        for (Long courseId : courseIds) {
            long cQuizzes = quizRepo.countByStudentIdAndCourseId(studentId, courseId);
            double cAvg = cQuizzes > 0 ? mapper.round2(quizRepo.avgScoreByStudentIdAndCourseId(studentId, courseId)) : 0.0;
            double cPass = cQuizzes > 0 ? mapper.round2(quizRepo.passRateByStudentIdAndCourseId(studentId, courseId) * 100.0) : 0.0;
            long cSessions = sessionRepo.countByStudentIdAndCourseId(studentId, courseId);
            long cMinutes = sessionRepo.sumDurationByStudentIdAndCourseId(studentId, courseId);
            long cPosts = forumRepo.countByAuthorIdAndCourseId(studentId, courseId);
            courseSummaries.add(new StudentProgressResponse.CourseSummary(
                    courseId, cQuizzes, cAvg, cPass, cSessions, cMinutes, cPosts));
        }

        StudentProgressResponse.TrendInfo trend = computeTrend(studentId);

        return new StudentProgressResponse(
                studentId,
                quizzesTaken,
                avgScore,
                passRate,
                sessionCount,
                totalTutoringMinutes,
                forumPosts,
                courseSummaries,
                trend
        );
    }

    private StudentProgressResponse.TrendInfo computeTrend(Long studentId) {
        List<QuizStat> ordered = quizRepo.findByStudentIdOrderBySubmittedAtDesc(studentId);
        if (ordered.isEmpty()) {
            return new StudentProgressResponse.TrendInfo(null, null, "INSUFFICIENT_DATA");
        }
        int recentCount = Math.min(3, ordered.size());
        double recentAvg = mapper.round2(ordered.subList(0, recentCount).stream()
                .mapToDouble(QuizStat::getScore)
                .average()
                .orElse(0.0));

        if (ordered.size() < 4) {
            return new StudentProgressResponse.TrendInfo(recentAvg, null, "INSUFFICIENT_DATA");
        }

        double previousAvg = mapper.round2(ordered.subList(3, ordered.size()).stream()
                .mapToDouble(QuizStat::getScore)
                .average()
                .orElse(0.0));

        String direction;
        if (recentAvg - previousAvg > 2.0) {
            direction = "UP";
        } else if (previousAvg - recentAvg > 2.0) {
            direction = "DOWN";
        } else {
            direction = "STABLE";
        }
        return new StudentProgressResponse.TrendInfo(recentAvg, previousAvg, direction);
    }

    @Transactional(readOnly = true)
    public CourseAnalyticsResponse getCourseAnalytics(Long courseId) {
        long sessionsCompleted = sessionRepo.countCompletedByCourseId(courseId);
        long quizCount = quizRepo.countByCourseId(courseId);
        long forumPosts = forumRepo.countByCourseId(courseId);

        if (sessionsCompleted == 0 && quizCount == 0 && forumPosts == 0) {
            throw new ResourceNotFoundException("No analytics data found for course id=" + courseId);
        }

        double avgQuizScore = quizCount > 0 ? mapper.round2(quizRepo.avgScoreByCourseId(courseId)) : 0.0;
        double passRate = quizCount > 0 ? mapper.round2(quizRepo.passRateByCourseId(courseId) * 100.0) : 0.0;

        Set<Long> activeStudents = new HashSet<>();
        activeStudents.addAll(sessionRepo.findDistinctStudentIdsByCourseId(courseId));
        activeStudents.addAll(quizRepo.findDistinctStudentIdsByCourseId(courseId));
        activeStudents.addAll(forumRepo.findDistinctAuthorIdsByCourseId(courseId));

        long distinctTutors = sessionRepo.countDistinctTutorsByCourseId(courseId);

        return new CourseAnalyticsResponse(
                courseId,
                sessionsCompleted,
                avgQuizScore,
                passRate,
                activeStudents.size(),
                forumPosts,
                distinctTutors
        );
    }

    @Transactional
    public DashboardResponse getDashboard() {
        long totalSessions = sessionRepo.countAllCompleted();
        long distinctTutors = sessionRepo.countDistinctTutors();
        long distinctStudents = sessionRepo.countDistinctStudents();
        double avgQuizScore = mapper.round2(quizRepo.avgScoreAll());
        double passRate = mapper.round2(quizRepo.passRateAll() * 100.0);
        long totalForumPosts = forumRepo.countAll();

        List<DashboardResponse.SessionsPerCourse> sessionsPerCourse =
                mapper.toSessionsPerCourse(sessionRepo.countCompletedGroupByCourse());
        List<TutorRankResponse> top3Tutors =
                mapper.toRankedTutors(sessionRepo.findTutorRankingData(), 3);

        // Persist/refresh Indicator snapshots
        LocalDateTime now = LocalDateTime.now();
        upsertIndicator(IndicatorType.TOTAL_SESSIONS, null, totalSessions, now);
        upsertIndicator(IndicatorType.TOTAL_TUTORS, null, distinctTutors, now);
        upsertIndicator(IndicatorType.TOTAL_STUDENTS, null, distinctStudents, now);
        upsertIndicator(IndicatorType.AVG_QUIZ_SCORE, null, avgQuizScore, now);
        upsertIndicator(IndicatorType.QUIZ_PASS_RATE, null, passRate, now);
        upsertIndicator(IndicatorType.TOTAL_FORUM_POSTS, null, totalForumPosts, now);

        for (DashboardResponse.SessionsPerCourse spc : sessionsPerCourse) {
            upsertIndicator(IndicatorType.SESSIONS_BY_COURSE, spc.courseId(), spc.sessionCount(), now);
        }
        for (TutorRankResponse tutor : top3Tutors) {
            upsertIndicator(IndicatorType.TOP_TUTOR_SCORE, tutor.tutorId(), tutor.score(), now);
        }

        return new DashboardResponse(
                totalSessions,
                distinctTutors,
                distinctStudents,
                avgQuizScore,
                passRate,
                totalForumPosts,
                sessionsPerCourse,
                top3Tutors
        );
    }

    private void upsertIndicator(IndicatorType type, Long refId, double value, LocalDateTime computedAt) {
        Indicator indicator = indicatorRepo.findByTypeAndRefId(type, refId)
                .orElseGet(() -> new Indicator(type, value, computedAt, refId));
        indicator.setValue(value);
        indicator.setComputedAt(computedAt);
        indicatorRepo.save(indicator);
    }

    @Transactional(readOnly = true)
    public List<TutorRankResponse> getTopTutors(int limit, Long courseId) {
        if (limit < 1 || limit > 50) {
            throw new IllegalArgumentException("Parameter 'limit' must be between 1 and 50");
        }
        List<Object[]> rawRows = (courseId != null)
                ? sessionRepo.findTutorRankingDataByCourse(courseId)
                : sessionRepo.findTutorRankingData();
        return mapper.toRankedTutors(rawRows, limit);
    }

    @Transactional(readOnly = true)
    public WeeklyReportResponse getWeeklyReport(LocalDate weekStartParam) {
        LocalDate start = (weekStartParam != null)
                ? weekStartParam
                : LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = start.plusDays(6);

        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = start.plusDays(7).atStartOfDay();

        List<Object[]> sessionRows = sessionRepo.findCompletedInRange(startDt, endDt);
        long sessionsCompleted = sessionRows.size();

        Map<String, Long> sessionsByDay = new LinkedHashMap<>();
        for (DayOfWeek dow : DayOfWeek.values()) {
            sessionsByDay.put(dow.name(), 0L);
        }
        Map<Long, Long> courseCounts = new HashMap<>();

        for (Object[] row : sessionRows) {
            LocalDateTime completedAt = (LocalDateTime) row[0];
            Long courseId = ((Number) row[1]).longValue();
            String dayKey = completedAt.getDayOfWeek().name();
            sessionsByDay.merge(dayKey, 1L, Long::sum);
            courseCounts.merge(courseId, 1L, Long::sum);
        }

        List<DashboardResponse.SessionsPerCourse> sessionsByCourse = courseCounts.entrySet().stream()
                .map(e -> new DashboardResponse.SessionsPerCourse(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(DashboardResponse.SessionsPerCourse::sessionCount).reversed()
                        .thenComparingLong(DashboardResponse.SessionsPerCourse::courseId))
                .toList();

        long quizSubmissions = quizRepo.countInRange(startDt, endDt);
        double avgQuizScore = quizSubmissions > 0 ? mapper.round2(quizRepo.avgScoreInRange(startDt, endDt)) : 0.0;
        double passRate = quizSubmissions > 0 ? mapper.round2(quizRepo.passRateInRange(startDt, endDt) * 100.0) : 0.0;
        long forumPosts = forumRepo.countInRange(startDt, endDt);

        List<TutorRankResponse> topInWeek = mapper.toRankedTutors(
                sessionRepo.findTutorRankingInRange(startDt, endDt), 1);
        TutorRankResponse bestTutor = topInWeek.isEmpty() ? null : topInWeek.get(0);

        return new WeeklyReportResponse(
                start,
                end,
                sessionsCompleted,
                sessionsByDay,
                sessionsByCourse,
                quizSubmissions,
                avgQuizScore,
                passRate,
                forumPosts,
                bestTutor
        );
    }
}
