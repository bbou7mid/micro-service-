package com.peerlearn.profile;

import com.peerlearn.profile.event.AccountRegisteredEvent;
import com.peerlearn.profile.event.SessionRatedEvent;
import com.peerlearn.profile.messaging.RabbitConfig;
import com.peerlearn.profile.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contrat d'echange avec MS1 (AccountRegistered) et MS4/MS6 (SessionRated) :
 * on passe par le MEME convertisseur JSON que les listeners RabbitMQ, avec des messages
 * dans le format reellement produit par les autres services (types inferes depuis la methode listener).
 */
@SpringBootTest
@Transactional
class EventContractTest {

    @Autowired ProfileService service;

    private final MessageConverter converter = new RabbitConfig().jsonMessageConverter();

    private <T> T read(String json, Class<T> type) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setInferredArgumentType(type);
        return type.cast(converter.fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), props)));
    }

    @Test
    void ms1_accountRegistered_dateAsIsoString() {
        AccountRegisteredEvent e = read("""
                {"accountId":12,"keycloakId":"3f2c-uuid","email":"a@esprit.tn","fullName":"Alice",
                 "role":"STUDENT","registeredAt":"2026-12-07T09:00:00"}""", AccountRegisteredEvent.class);
        assertEquals(12L, e.accountId());
        assertEquals("STUDENT", e.role());
        assertEquals("Alice", e.fullName());
    }

    @Test
    void ms1_accountRegistered_dateAsArray_andUnknownField() {
        AccountRegisteredEvent e = read("""
                {"accountId":13,"keycloakId":"k","email":"b@esprit.tn","fullName":null,
                 "role":"TEACHER","registeredAt":[2026,12,7,9,0,0],"someFutureField":true}""",
                AccountRegisteredEvent.class);
        assertEquals(13L, e.accountId());
        assertEquals("TEACHER", e.role());
        assertNull(e.fullName());
    }

    @Test
    void ms1_event_createsProfile_endToEnd() {
        AccountRegisteredEvent e = read("""
                {"accountId":501,"keycloakId":"k","email":"c@esprit.tn","fullName":"Chedly",
                 "role":"STUDENT","registeredAt":"2026-12-07T09:00:00"}""", AccountRegisteredEvent.class);
        service.createFromAccount(e);
        assertEquals("Chedly", service.getByAccount(501L).fullName());
    }

    @Test
    void sessionRated_format_sharedWithMs6() {
        SessionRatedEvent e = read("""
                {"sessionId":5,"tutorId":3,"rating":4,"ratedAt":"2026-12-07T10:00:00"}""",
                SessionRatedEvent.class);
        assertEquals(5L, e.sessionId());
        assertEquals(3L, e.tutorId());
        assertEquals(4, e.rating());
    }

    @Test
    void sessionRated_withoutRatedAt_andExtraFields() {
        SessionRatedEvent e = read("""
                {"sessionId":6,"tutorId":3,"rating":5,"studentId":9}""", SessionRatedEvent.class);
        assertEquals(5, e.rating());
    }

    @Test
    void sessionRated_event_updatesReputation_endToEnd() {
        service.createFromAccount(read("""
                {"accountId":502,"email":"t@esprit.tn","fullName":"Tuteur","role":"STUDENT"}""",
                AccountRegisteredEvent.class));
        long profileId = service.getByAccount(502L).id();

        SessionRatedEvent e = read("{\"sessionId\":77,\"tutorId\":" + profileId + ",\"rating\":4,"
                + "\"ratedAt\":\"2026-12-07T10:00:00\"}", SessionRatedEvent.class);
        assertTrue(service.applySessionRated(e));
        assertEquals(4.0, service.reputation(profileId).rating(), 0.001);
    }

    @Test
    void topology_matchesOtherServices() {
        assertEquals("peerlearn.events", RabbitConfig.EXCHANGE_NAME);          // MS1 / MS6
        assertEquals("AccountRegistered", RabbitConfig.RK_ACCOUNT_REGISTERED); // MS1
        assertEquals("SessionRated", RabbitConfig.RK_SESSION_RATED);           // MS4 / MS6
        assertEquals("profile.account-registered", RabbitConfig.QUEUE_ACCOUNT_REGISTERED); // slide 13
    }
}
