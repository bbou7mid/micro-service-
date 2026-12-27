package esprit.peerlearn.tutoring_service.service;

import esprit.peerlearn.tutoring_service.client.ProfileClient;
import esprit.peerlearn.tutoring_service.client.TutorDto;
import esprit.peerlearn.tutoring_service.config.AuthUser;
import esprit.peerlearn.tutoring_service.dto.AcceptDto;
import esprit.peerlearn.tutoring_service.dto.HelpRequestDto;
import esprit.peerlearn.tutoring_service.entity.HelpRequest;
import esprit.peerlearn.tutoring_service.entity.SessionStatus;
import esprit.peerlearn.tutoring_service.entity.TutoringSession;
import esprit.peerlearn.tutoring_service.messaging.EventPublisher;
import esprit.peerlearn.tutoring_service.messaging.SessionCompletedEvent;
import esprit.peerlearn.tutoring_service.messaging.SessionRatedEvent;
import esprit.peerlearn.tutoring_service.repository.HelpRequestRepository;
import esprit.peerlearn.tutoring_service.repository.SessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TutoringService {

    private final HelpRequestRepository requests;
    private final SessionRepository sessions;
    private final ProfileClient profileClient;
    private final EventPublisher events;

    public HelpRequest createRequest(HelpRequestDto dto, AuthUser user) {
        HelpRequest request = new HelpRequest();
        request.setStudentId(isAdmin(user) ? dto.studentId() : user.accountId());
        request.setCourseId(dto.courseId());
        request.setTopic(dto.topic());
        request.setStatus("OPEN");
        return requests.save(request);
    }

    // Chacun ne voit que ses seances (comme etudiant ou tuteur)
    public List<TutoringSession> sessionsOf(AuthUser user, String authorization) {
        return sessions.findAll().stream()
                .filter(s -> isAdmin(user) || isParticipant(s, user, authorization))
                .toList();
    }

    public List<TutorDto> proposeTutors(Long requestId, String authorization) {
        HelpRequest request = findRequest(requestId);
        return profileClient.getTutors(request.getCourseId(), authorization);
    }

    @Transactional
    public TutoringSession accept(Long requestId, AcceptDto dto, AuthUser user, String authorization) {
        HelpRequest request = findRequest(requestId);
        Long tutorAccount = tutorAccount(dto.tutorId(), authorization);

        if (tutorAccount == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Profil du tuteur introuvable ou MS2 indisponible");
        }
        if (tutorAccount.equals(request.getStudentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu ne peux pas être ton propre tuteur");
        }
        if (!isAdmin(user)
                && !Objects.equals(user.accountId(), request.getStudentId())
                && !Objects.equals(user.accountId(), tutorAccount)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seuls l'auteur de la demande ou le tuteur peuvent accepter");
        }
        if (!"OPEN".equals(request.getStatus())) {
            throw alreadyAccepted();
        }
        if (sessions.existsByTutorIdAndScheduledAtAndStatus(
                dto.tutorId(), dto.scheduledAt(), SessionStatus.PLANNED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le tuteur a déjà une séance à cet horaire");
        }

        if (requests.markMatched(requestId) == 0) {
            throw alreadyAccepted();
        }
        request.setStatus("MATCHED");
        TutoringSession session = new TutoringSession();
        session.setTutorId(dto.tutorId());
        session.setScheduledAt(dto.scheduledAt());
        session.setDurationMin(dto.durationMin());
        session.setStatus(SessionStatus.PLANNED);
        session.setHelpRequest(request);

        return sessions.save(session);
    }

    private static ResponseStatusException alreadyAccepted() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande a déjà été acceptée");
    }

    @Transactional
    public TutoringSession changeStatus(Long sessionId, SessionStatus newStatus,
                                        AuthUser user, String authorization) {
        TutoringSession session = findSession(sessionId);

        if (!isAdmin(user) && !isParticipant(session, user, authorization)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seuls les participants peuvent changer le statut");
        }
        if (session.getStatus() != SessionStatus.PLANNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette séance est déjà terminée ou annulée");
        }
        if (newStatus == SessionStatus.PLANNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Choisis DONE ou CANCELLED");
        }

        session.setStatus(newStatus);
        TutoringSession saved = sessions.save(session);

        if (newStatus == SessionStatus.DONE) {
            events.publish("SessionCompleted", new SessionCompletedEvent(
                    saved.getId(),
                    saved.getTutorId(),
                    saved.getHelpRequest().getStudentId(),
                    saved.getHelpRequest().getCourseId(),
                    saved.getDurationMin(),
                    LocalDateTime.now()));
        }
        return saved;
    }

    @Transactional
    public TutoringSession rate(Long sessionId, int rating, AuthUser user) {
        TutoringSession session = findSession(sessionId);

        if (!isAdmin(user)
                && !Objects.equals(session.getHelpRequest().getStudentId(), user.accountId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul l'étudiant de la séance peut la noter");
        }
        if (session.getStatus() != SessionStatus.DONE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "On ne peut noter qu'une séance terminée (DONE)");
        }
        if (session.getRating() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cette séance a déjà une note");
        }

        session.setRating(rating);
        TutoringSession saved = sessions.save(session);
        events.publish("SessionRated", new SessionRatedEvent(
                saved.getId(), saved.getTutorId(), rating, LocalDateTime.now()));
        return saved;
    }

    private HelpRequest findRequest(Long id) {
        return requests.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    private TutoringSession findSession(Long id) {
        return sessions.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Séance introuvable"));
    }

    private boolean isAdmin(AuthUser user) {
        return "ADMIN".equals(user.role());
    }

    private boolean isParticipant(TutoringSession s, AuthUser user, String authorization) {
        if (user.accountId() == null) {
            return false;
        }
        return user.accountId().equals(s.getHelpRequest().getStudentId())
                || user.accountId().equals(tutorAccount(s.getTutorId(), authorization));
    }

    private Long tutorAccount(Long profileId, String authorization) {
        TutorDto profile = profileClient.getProfile(profileId, authorization);
        return profile == null ? null : profile.accountId();
    }
}
