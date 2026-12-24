package com.peerlearn.forum.controller;

import com.peerlearn.forum.dto.ChatMessageRequest;
import com.peerlearn.forum.dto.ChatMessageResponse;
import com.peerlearn.forum.security.CurrentUser;
import com.peerlearn.forum.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Historique du chat ; les messages en direct passent par /ws")
public class ChatController {

    private final ChatService chat;

    /** Message recu sur /app/chat/{courseId}, enregistre puis diffuse sur /topic/chat/{courseId}. */
    @MessageMapping("/chat/{courseId}")
    @SendTo("/topic/chat/{courseId}")
    public ChatMessageResponse send(@DestinationVariable Long courseId,
                                    @Valid @Payload ChatMessageRequest message,
                                    Authentication authentication) {
        return chat.save(courseId, message.content(), (CurrentUser) authentication.getPrincipal());
    }

    @GetMapping("/api/forum/chat/{courseId}/messages")
    @Operation(summary = "Lire les derniers messages du chat d'un cours")
    public List<ChatMessageResponse> history(@PathVariable Long courseId,
                                             @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        return chat.history(courseId, limit);
    }
}
