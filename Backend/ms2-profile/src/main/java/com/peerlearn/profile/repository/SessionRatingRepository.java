package com.peerlearn.profile.repository;

import com.peerlearn.profile.model.SessionRating;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionRatingRepository extends JpaRepository<SessionRating, Long> {

    boolean existsBySessionId(Long sessionId);
}
