package com.peerlearn.forum.service;

import com.peerlearn.forum.document.ChatMessage;
import com.peerlearn.forum.dto.ChatMessageResponse;
import com.peerlearn.forum.mapper.ForumMapper;
import com.peerlearn.forum.repository.ChatMessageRepository;
import com.peerlearn.forum.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository messages;
    private final ForumMapper mapper;

    public ChatMessageResponse save(Long courseId, String content, CurrentUser user) {
        ForumService.requireAccount(user);
        return mapper.toResponse(messages.save(ChatMessage.builder()
            .courseId(courseId)
            .senderId(user.userId())
            .content(content.trim())
            .sentAt(ForumService.now())
            .build()));
    }

    /** Les derniers messages, du plus ancien au plus recent. */
    public List<ChatMessageResponse> history(Long courseId, int limit) {
        List<ChatMessageResponse> list = new ArrayList<>(messages
            .findByCourseIdOrderBySentAtDesc(courseId, PageRequest.of(0, limit))
            .stream().map(mapper::toResponse).toList());
        Collections.reverse(list);
        return list;
    }
}
