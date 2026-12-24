package esprit.peerlearn.tutoring_service.repository;

import esprit.peerlearn.tutoring_service.entity.HelpRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {
}
