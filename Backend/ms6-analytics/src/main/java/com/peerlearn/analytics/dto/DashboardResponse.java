package com.peerlearn.analytics.dto;

import java.util.List;

public record DashboardResponse(
        long totalSessionsCompleted,
        long distinctTutors,
        long distinctStudents,
        double averageQuizScore,
        double quizPassRate,
        long totalForumPosts,
        List<SessionsPerCourse> sessionsPerCourse,
        List<TutorRankResponse> top3Tutors
) {
    public record SessionsPerCourse(Long courseId, long sessionCount) {}
}
