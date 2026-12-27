package com.peerlearn.profile.service;

import com.peerlearn.profile.dto.*;
import com.peerlearn.profile.event.AccountRegisteredEvent;
import com.peerlearn.profile.event.SessionRatedEvent;
import com.peerlearn.profile.config.AuthUser;
import com.peerlearn.profile.exception.ConflictException;
import com.peerlearn.profile.exception.ForbiddenException;
import com.peerlearn.profile.exception.NotFoundException;
import com.peerlearn.profile.model.Availability;
import com.peerlearn.profile.model.ProfileSubject;
import com.peerlearn.profile.model.SessionRating;
import com.peerlearn.profile.model.StudentProfile;
import com.peerlearn.profile.repository.AvailabilityRepository;
import com.peerlearn.profile.repository.ProfileSubjectRepository;
import com.peerlearn.profile.repository.SessionRatingRepository;
import com.peerlearn.profile.repository.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    private final StudentProfileRepository profiles;
    private final ProfileSubjectRepository subjects;
    private final AvailabilityRepository availabilities;
    private final SessionRatingRepository ratings;

    public ProfileService(StudentProfileRepository profiles,
                          ProfileSubjectRepository subjects,
                          AvailabilityRepository availabilities,
                          SessionRatingRepository ratings) {
        this.profiles = profiles;
        this.subjects = subjects;
        this.availabilities = availabilities;
        this.ratings = ratings;
    }

    // ------------------------------------------------------------------ API REST

    /** 201, 400 (accountId absent), 403 (compte d'un autre), 409 (profil deja existant pour ce compte). */
    public ProfileResponse create(Long accountId, String fullName, String level, AuthUser caller) {
        if (accountId == null) {
            throw new IllegalArgumentException("accountId est requis (absent de la requete et du jeton)");
        }
        requireSelf(accountId, caller);
        if (profiles.existsByAccountId(accountId)) {
            throw new ConflictException("Un profil existe deja pour le compte " + accountId);
        }
        StudentProfile saved = profiles.save(new StudentProfile(accountId, fullName.trim(), blankToNull(level)));
        return toResponse(saved);
    }

    /** 200, 404 */
    @Transactional(readOnly = true)
    public ProfileResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public ProfileResponse getByAccount(Long accountId) {
        return profiles.findByAccountId(accountId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Aucun profil pour le compte " + accountId));
    }

    /** 200, 400, 403, 404 */
    public ProfileResponse update(Long id, UpdateProfileRequest r, AuthUser caller) {
        StudentProfile p = findOwn(id, caller);
        p.setFullName(r.fullName().trim());
        p.setLevel(blankToNull(r.level()));
        return toResponse(p);
    }

    /** 201, 400, 403, 404. Idempotent : redeclarer la meme matiere/type renvoie l'existante. */
    public SubjectResponse addSubject(Long profileId, SubjectRequest r, AuthUser caller) {
        StudentProfile p = findOwn(profileId, caller);
        ProfileSubject s = subjects.findByProfileIdAndCourseIdAndType(profileId, r.courseId(), r.type())
                .orElseGet(() -> {
                    ProfileSubject saved = subjects.save(new ProfileSubject(p, r.courseId(), r.type()));
                    p.getSubjects().add(saved); // garde le cote parent coherent dans la meme session
                    return saved;
                });
        return toResponse(s);
    }

    /** 201, 400 (jour inconnu, fin <= debut), 403, 404 */
    public AvailabilityResponse addAvailability(Long profileId, AvailabilityRequest r, AuthUser caller) {
        StudentProfile p = findOwn(profileId, caller);
        DayOfWeek day = parseDay(r.dayOfWeek());
        if (!r.endTime().isAfter(r.startTime())) {
            throw new IllegalArgumentException("endTime doit etre posterieure a startTime");
        }
        Availability saved = availabilities.save(new Availability(p, day.name(), r.startTime(), r.endTime()));
        p.getAvailabilities().add(saved); // garde le cote parent coherent dans la meme session
        return toResponse(saved);
    }

    /** 200 : tuteurs de la matiere, tries par note decroissante. */
    @Transactional(readOnly = true)
    public List<ProfileResponse> listTutors(Long courseId) {
        return profiles.findTutorsByCourseId(courseId).stream().map(this::toResponse).toList();
    }

    /** 200, 404 */
    @Transactional(readOnly = true)
    public ReputationResponse reputation(Long id) {
        StudentProfile p = find(id);
        return new ReputationResponse(p.getId(), p.getFullName(), p.getRating(), p.getRatingCount());
    }

    // ------------------------------------------------------------------ evenements RabbitMQ

    /** AccountRegistered : cree un profil vide pour chaque nouvel etudiant. Idempotent. */
    public void createFromAccount(AccountRegisteredEvent e) {
        if (e == null || e.accountId() == null) {
            log.warn("AccountRegistered ignore : accountId manquant");
            return;
        }
        if (!"STUDENT".equalsIgnoreCase(e.role())) {
            return; // enseignants et administrateurs n'ont pas de profil d'apprenant
        }
        if (profiles.existsByAccountId(e.accountId())) {
            return; // message rejoue
        }
        profiles.save(new StudentProfile(e.accountId(), blankToNull(e.fullName()), null));
    }

    /**
     * SessionRated : met a jour la note moyenne du tuteur.
     * Retourne true si la note a ete integree, false si elle a ete ignoree
     * (evenement invalide, session deja comptee, tuteur inconnu).
     */
    public boolean applySessionRated(SessionRatedEvent e) {
        if (e == null || e.sessionId() == null || e.tutorId() == null || e.rating() == null
                || e.rating() < 1 || e.rating() > 5) {
            log.warn("SessionRated ignore : evenement invalide {}", e);
            return false;
        }
        if (ratings.existsBySessionId(e.sessionId())) {
            log.info("SessionRated ignore : session {} deja comptee", e.sessionId());
            return false;
        }
        StudentProfile tutor = profiles.findByIdForUpdate(e.tutorId()).orElse(null);
        if (tutor == null) {
            log.warn("SessionRated ignore : tuteur (profil) {} introuvable", e.tutorId());
            return false;
        }
        tutor.addRating(e.rating());
        ratings.save(new SessionRating(e.sessionId(), tutor.getId(), e.rating()));
        log.info("Reputation du profil {} mise a jour : {} ({} notes)",
                tutor.getId(), tutor.getRating(), tutor.getRatingCount());
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private StudentProfile find(Long id) {
        return profiles.findById(id).orElseThrow(() -> new NotFoundException("Profil introuvable : " + id));
    }

    /** Chacun ne modifie que son propre profil, sauf l'administrateur. */
    private StudentProfile findOwn(Long id, AuthUser caller) {
        StudentProfile p = find(id);
        requireSelf(p.getAccountId(), caller);
        return p;
    }

    private static void requireSelf(Long accountId, AuthUser caller) {
        if (!"ADMIN".equals(caller.role()) && !accountId.equals(caller.accountId())) {
            throw new ForbiddenException("Vous ne pouvez modifier que votre propre profil");
        }
    }

    private static DayOfWeek parseDay(String raw) {
        try {
            return DayOfWeek.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("dayOfWeek invalide : '" + raw + "' (attendu MONDAY..SUNDAY)");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private SubjectResponse toResponse(ProfileSubject s) {
        return new SubjectResponse(s.getId(), s.getCourseId(), s.getType());
    }

    private AvailabilityResponse toResponse(Availability a) {
        return new AvailabilityResponse(a.getId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime());
    }

    private ProfileResponse toResponse(StudentProfile p) {
        return new ProfileResponse(
                p.getId(), p.getAccountId(), p.getFullName(), p.getLevel(), p.getRating(), p.getRatingCount(),
                p.getSubjects().stream().map(this::toResponse).toList(),
                p.getAvailabilities().stream().map(this::toResponse).toList());
    }
}
