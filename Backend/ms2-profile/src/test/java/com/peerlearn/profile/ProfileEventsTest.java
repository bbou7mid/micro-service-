package com.peerlearn.profile;

import com.peerlearn.profile.dto.ProfileResponse;
import com.peerlearn.profile.event.AccountRegisteredEvent;
import com.peerlearn.profile.event.SessionRatedEvent;
import com.peerlearn.profile.exception.NotFoundException;
import com.peerlearn.profile.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Traitement des evenements AccountRegistered (MS1) et SessionRated (MS4), sans broker. */
@SpringBootTest
@Transactional
class ProfileEventsTest {

    @Autowired ProfileService service;

    private static AccountRegisteredEvent account(long id, String role, String fullName) {
        return new AccountRegisteredEvent(id, "kc-" + id, "u" + id + "@peerlearn.tn", fullName, role, null);
    }

    // ------------------------------------------------------------ AccountRegistered

    @Test
    void accountRegistered_student_createsProfile() {
        service.createFromAccount(account(100, "STUDENT", "Sara Ben Ali"));
        ProfileResponse p = service.getByAccount(100L);
        assertEquals("Sara Ben Ali", p.fullName());
        assertEquals(0, p.ratingCount());
        assertEquals(0.0, p.rating());
    }

    @Test
    void accountRegistered_teacherOrAdmin_createsNothing() {
        service.createFromAccount(account(101, "TEACHER", "Prof"));
        service.createFromAccount(account(102, "ADMIN", "Root"));
        assertThrows(NotFoundException.class, () -> service.getByAccount(101L));
        assertThrows(NotFoundException.class, () -> service.getByAccount(102L));
    }

    @Test
    void accountRegistered_replayed_isIdempotent() {
        service.createFromAccount(account(103, "STUDENT", "Omar"));
        service.createFromAccount(account(103, "STUDENT", "Omar"));
        assertEquals("Omar", service.getByAccount(103L).fullName());
    }

    @Test
    void accountRegistered_withoutFullName_stillCreatesProfile() {
        service.createFromAccount(account(104, "student", null));
        assertNull(service.getByAccount(104L).fullName());
    }

    // ------------------------------------------------------------ SessionRated

    private long profileOf(long accountId) {
        service.createFromAccount(account(accountId, "STUDENT", "Tuteur " + accountId));
        return service.getByAccount(accountId).id();
    }

    @Test
    void sessionRated_updatesRunningAverage() {
        long tutor = profileOf(200);
        assertTrue(service.applySessionRated(new SessionRatedEvent(1L, tutor, 5, null)));
        assertTrue(service.applySessionRated(new SessionRatedEvent(2L, tutor, 4, null)));
        assertTrue(service.applySessionRated(new SessionRatedEvent(3L, tutor, 3, null)));
        var rep = service.reputation(tutor);
        assertEquals(4.0, rep.rating(), 0.001);
        assertEquals(3, rep.ratingCount());
    }

    @Test
    void sessionRated_averageRoundedToTwoDecimals() {
        long tutor = profileOf(201);
        service.applySessionRated(new SessionRatedEvent(10L, tutor, 5, null));
        service.applySessionRated(new SessionRatedEvent(11L, tutor, 5, null));
        service.applySessionRated(new SessionRatedEvent(12L, tutor, 4, null));
        assertEquals(4.67, service.reputation(tutor).rating(), 0.001);
    }

    @Test
    void sessionRated_sameSessionTwice_countedOnce() {
        long tutor = profileOf(202);
        assertTrue(service.applySessionRated(new SessionRatedEvent(20L, tutor, 5, null)));
        assertFalse(service.applySessionRated(new SessionRatedEvent(20L, tutor, 1, null)));
        var rep = service.reputation(tutor);
        assertEquals(5.0, rep.rating(), 0.001);
        assertEquals(1, rep.ratingCount());
    }

    @Test
    void sessionRated_unknownTutor_isIgnored() {
        assertFalse(service.applySessionRated(new SessionRatedEvent(30L, 987654L, 5, null)));
    }

    @Test
    void sessionRated_invalidPayload_isIgnored() {
        long tutor = profileOf(203);
        assertFalse(service.applySessionRated(new SessionRatedEvent(40L, tutor, 0, null)));
        assertFalse(service.applySessionRated(new SessionRatedEvent(41L, tutor, 6, null)));
        assertFalse(service.applySessionRated(new SessionRatedEvent(42L, tutor, null, null)));
        assertFalse(service.applySessionRated(new SessionRatedEvent(null, tutor, 3, null)));
        assertFalse(service.applySessionRated(new SessionRatedEvent(43L, null, 3, null)));
        assertFalse(service.applySessionRated(null));
        assertEquals(0, service.reputation(tutor).ratingCount());
    }
}
