package com.peerlearn.profile.repository;

import com.peerlearn.profile.model.Availability;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
}
