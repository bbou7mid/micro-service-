package com.peerlearn.analytics.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record WeeklyReportResponse(
        LocalDate weekStart,
        LocalDate weekEnd,
        long sessionsCompleted,
        Map<String, Long> sessionsByDay,          // "MONDAY" -> count
        List<DashboardResponse.SessionsPerCourse> sessionsByCourse,
        long quizSubmissions,
        double averageQuizScore,
        double quizPassRate,
        long forumPosts,
        TutorRankResponse bestTutor              // nullable if no sessions
) {}
