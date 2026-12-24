package esprit.peerlearn.tutoring_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "profile", url = "${profile.service.url:}", fallback = ProfileClientFallback.class)
public interface ProfileClient {

    @GetMapping("/api/profiles/tutors")
    List<TutorDto> getTutors(@RequestParam("courseId") Long courseId,
                             @RequestHeader(value = "Authorization", required = false) String authorization);

    @GetMapping("/api/profiles/{id}")
    TutorDto getProfile(@PathVariable("id") Long id,
                        @RequestHeader(value = "Authorization", required = false) String authorization);
}
