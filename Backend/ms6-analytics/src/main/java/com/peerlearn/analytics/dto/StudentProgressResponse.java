package com.peerlearn.analytics.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;

public record StudentProgressResponse(
        Long studentId,
        long quizzesTaken,
        double averageScore,
        double passRate,
        long sessionCount,
        long totalTutoringMinutes,
        long forumPosts,
        List<CourseSummary> courseSummaries,
        TrendInfo trend
) {
    public record CourseSummary(
            Long courseId,
            long quizzesTaken,
            double averageScore,
            double passRate,
            long sessionCount,
            long tutoringMinutes,
            long forumPosts
    ) {}

    public record TrendInfo(
            Double recentAvgScore,   // last 3 quizzes
            Double previousAvgScore, // quizzes before those
            String direction         // UP / DOWN / STABLE / INSUFFICIENT_DATA
    ) {}
}
