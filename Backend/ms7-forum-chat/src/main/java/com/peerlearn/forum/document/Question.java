package com.peerlearn.forum.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("questions")
public class Question {
    @Id
    private String id;
    private String title;
    private String content;
    private Long authorId;
    @Indexed
    private Long courseId;
    private LocalDateTime createdAt;
    /** Vrai quand RabbitMQ a confirme l'evenement PostCreated. */
    @Indexed
    private boolean eventSent;
}
