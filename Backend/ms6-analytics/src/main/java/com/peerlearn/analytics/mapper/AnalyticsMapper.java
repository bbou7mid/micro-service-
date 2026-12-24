package com.peerlearn.analytics.mapper;

import com.peerlearn.analytics.dto.DashboardResponse;
import com.peerlearn.analytics.dto.TutorRankResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Maps repository aggregation rows into response DTOs and computes derived scores.
 */
@Component
public class AnalyticsMapper {

    public double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /**
     * Computes tutor ranking score:
     * score = avgRating * 0.7 + (min(sessionsCompleted, 10) / 10.0 * 5.0) * 0.3
     */
    public double computeTutorScore(long sessionsCompleted, double avgRating) {
        double volumeComponent = (Math.min(sessionsCompleted, 10L) / 10.0) * 5.0;
        return round2(avgRating * 0.7 + volumeComponent * 0.3);
    }

    public List<TutorRankResponse> toRankedTutors(List<Object[]> rawRows, int limit) {
        List<TutorRankResponse> unranked = new ArrayList<>(rawRows.size());
        for (Object[] row : rawRows) {
            long tutorId = ((Number) row[0]).longValue();
            long sessionsCompleted = ((Number) row[1]).longValue();
            if (sessionsCompleted <= 0) {
                continue;
            }
            double avgRating = row[2] != null ? round2(((Number) row[2]).doubleValue()) : 0.0;
            long ratingCount = ((Number) row[3]).longValue();
            double score = computeTutorScore(sessionsCompleted, avgRating);
            unranked.add(new TutorRankResponse(tutorId, sessionsCompleted, avgRating, ratingCount, score, 0));
        }

        unranked.sort(Comparator
                .comparingDouble(TutorRankResponse::score).reversed()
                .thenComparing(Comparator.comparingLong(TutorRankResponse::sessionsCompleted).reversed())
                .thenComparingLong(TutorRankResponse::tutorId));

        int max = Math.min(limit, unranked.size());
        List<TutorRankResponse> ranked = new ArrayList<>(max);
        for (int i = 0; i < max; i++) {
            TutorRankResponse t = unranked.get(i);
            ranked.add(new TutorRankResponse(
                    t.tutorId(),
                    t.sessionsCompleted(),
                    t.averageRating(),
                    t.ratingCount(),
                    t.score(),
                    i + 1
            ));
        }
        return ranked;
    }

    public List<DashboardResponse.SessionsPerCourse> toSessionsPerCourse(List<Object[]> rawRows) {
        return rawRows.stream()
                .map(r -> new DashboardResponse.SessionsPerCourse(
                        ((Number) r[0]).longValue(),
                        ((Number) r[1]).longValue()))
                .sorted(Comparator.comparingLong(DashboardResponse.SessionsPerCourse::sessionCount).reversed()
                        .thenComparingLong(DashboardResponse.SessionsPerCourse::courseId))
                .toList();
    }
}
