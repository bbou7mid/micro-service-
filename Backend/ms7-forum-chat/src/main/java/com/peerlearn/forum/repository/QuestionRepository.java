package com.peerlearn.forum.repository;

import com.peerlearn.forum.document.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface QuestionRepository extends MongoRepository<Question, String> {
    Page<Question> findByCourseId(Long courseId, Pageable pageable);

    List<Question> findTop100ByEventSentFalseOrderByCreatedAtAsc();
}
