package esprit.peerlearn.tutoring_service.repository;

import esprit.peerlearn.tutoring_service.entity.SessionStatus;
import esprit.peerlearn.tutoring_service.entity.TutoringSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SessionRepository extends JpaRepository<TutoringSession, Long> {

    boolean existsByTutorIdAndScheduledAtAndStatus(
            Long tutorId,
            LocalDateTime scheduledAt,
            SessionStatus status
    );

    @Query("select s from TutoringSession s where s.tutorId = :u or s.helpRequest.studentId = :u")
    List<TutoringSession> findByUser(@Param("u") Long userId);
}
