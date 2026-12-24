package esprit.peerlearn.tutoring_service.client;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProfileClientFallback implements ProfileClient {

    @Override
    public List<TutorDto> getTutors(Long courseId, String authorization) {
        return List.of();
    }

    @Override
    public TutorDto getProfile(Long id, String authorization) {
        return null;
    }
}
