package com.peerlearn.analytics.dto;

public record CourseAnalyticsResponse(
        Long courseId,
        long sessionsCompleted,
        double averageQuizScore,
        double quizPassRate,
        long distinctActiveStudents,
        long forumPosts,
        long distinctTutors
) {}
