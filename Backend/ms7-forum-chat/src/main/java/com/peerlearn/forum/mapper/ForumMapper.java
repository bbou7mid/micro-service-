package com.peerlearn.forum.mapper;

import com.peerlearn.forum.document.Answer;
import com.peerlearn.forum.document.ChatMessage;
import com.peerlearn.forum.document.Question;
import com.peerlearn.forum.dto.AnswerResponse;
import com.peerlearn.forum.dto.ChatMessageResponse;
import com.peerlearn.forum.dto.QuestionResponse;
import org.springframework.stereotype.Component;

@Component
public class ForumMapper {

    public QuestionResponse toResponse(Question q, long answerCount) {
        return new QuestionResponse(q.getId(), q.getTitle(), q.getContent(), q.getAuthorId(),
            q.getCourseId(), q.getCreatedAt(), answerCount);
    }

    public AnswerResponse toResponse(Answer a) {
        return new AnswerResponse(a.getId(), a.getQuestionId(), a.getContent(), a.getAuthorId(),
            a.getCreatedAt(), a.isAccepted(), a.getVotes());
    }

    public ChatMessageResponse toResponse(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getCourseId(), m.getSenderId(), m.getContent(), m.getSentAt());
    }
}
