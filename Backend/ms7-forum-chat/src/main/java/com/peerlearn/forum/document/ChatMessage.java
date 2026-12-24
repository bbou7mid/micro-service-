package com.peerlearn.forum.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("chat_messages")
@CompoundIndex(def = "{'courseId': 1, 'sentAt': -1}")
public class ChatMessage {
    @Id
    private String id;
    private Long courseId;
    private Long senderId;
    private String content;
    private LocalDateTime sentAt;
}
