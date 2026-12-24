package com.peerlearn.forum.messaging;

import com.peerlearn.forum.document.Question;
import com.peerlearn.forum.dto.event.PostCreatedEvent;
import com.peerlearn.forum.repository.QuestionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Envoie les PostCreated des questions enregistrees et recommence tant que le
 * broker ne les a pas confirmes. MS6 ignore les doublons (meme postId).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostEventRelay {

    private final QuestionRepository questions;
    private final PostEventPublisher publisher;
    private final MongoTemplate mongo;

    @Scheduled(fixedDelayString = "${app.events.relay-delay-ms:3000}")
    public void relay() {
        for (Question q : questions.findTop100ByEventSentFalseOrderByCreatedAtAsc()) {
            try {
                publisher.publish(new PostCreatedEvent(q.getId(), q.getAuthorId(), q.getCourseId(), q.getCreatedAt()));
            } catch (RuntimeException e) {
                log.warn("PostCreated not delivered for question {}, will retry: {}", q.getId(), e.getMessage());
                return;
            }
            // mise a jour ciblee : un save() recreerait une question supprimee entre-temps
            mongo.updateFirst(Query.query(Criteria.where("_id").is(q.getId())),
                Update.update("eventSent", true), Question.class);
        }
    }
}
