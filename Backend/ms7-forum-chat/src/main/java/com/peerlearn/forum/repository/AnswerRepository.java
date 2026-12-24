package com.peerlearn.forum.repository;

import com.peerlearn.forum.document.Answer;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AnswerRepository extends MongoRepository<Answer, String> {
    List<Answer> findByQuestionIdOrderByAcceptedDescVotesDescCreatedAtAsc(String questionId);

    long countByQuestionId(String questionId);

    void deleteByQuestionId(String questionId);
}
