package com.peerlearn.analytics.repository;

import com.peerlearn.analytics.entity.Indicator;
import com.peerlearn.analytics.entity.IndicatorType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IndicatorRepository extends JpaRepository<Indicator, Long> {
    Optional<Indicator> findByTypeAndRefId(IndicatorType type, Long refId);
}
