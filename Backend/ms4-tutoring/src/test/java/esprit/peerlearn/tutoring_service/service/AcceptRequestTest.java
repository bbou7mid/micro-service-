package esprit.peerlearn.tutoring_service.service;

import esprit.peerlearn.tutoring_service.client.ProfileClient;
import esprit.peerlearn.tutoring_service.client.TutorDto;
import esprit.peerlearn.tutoring_service.config.AuthUser;
import esprit.peerlearn.tutoring_service.dto.AcceptDto;
import esprit.peerlearn.tutoring_service.entity.HelpRequest;
import esprit.peerlearn.tutoring_service.entity.TutoringSession;
import esprit.peerlearn.tutoring_service.messaging.EventPublisher;
import esprit.peerlearn.tutoring_service.repository.HelpRequestRepository;
import esprit.peerlearn.tutoring_service.repository.SessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AcceptRequestTest {

    private final HelpRequestRepository requests = mock(HelpRequestRepository.class);
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final ProfileClient profiles = mock(ProfileClient.class);
    private final TutoringService service =
            new TutoringService(requests, sessions, profiles, mock(EventPublisher.class));

    private final AuthUser student = new AuthUser(3L, "s@peerlearn.tn", "STUDENT");
    private final AcceptDto dto = new AcceptDto(68L, LocalDateTime.now().plusDays(1), 30);

    @BeforeEach
    void setUp() {
        HelpRequest request = new HelpRequest();
        request.setId(1L);
        request.setStudentId(3L);
        request.setStatus("OPEN");
        when(requests.findById(1L)).thenReturn(Optional.of(request));
        when(profiles.getProfile(eq(68L), any())).thenReturn(new TutorDto(68L, 4L, "Karim", "L3"));
        when(requests.markMatched(1L)).thenReturn(1);
        when(sessions.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void secondAccept_gives409() {
        TutoringSession session = service.accept(1L, dto, student, null);
        assertThat(session.getHelpRequest().getStatus()).isEqualTo("MATCHED");
        assertConflict();
    }

    @Test
    void acceptAtTheSameTime_gives409() {
        when(requests.markMatched(1L)).thenReturn(0);
        assertConflict();
    }

    private void assertConflict() {
        assertThatThrownBy(() -> service.accept(1L, dto, student, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(409));
    }
}
