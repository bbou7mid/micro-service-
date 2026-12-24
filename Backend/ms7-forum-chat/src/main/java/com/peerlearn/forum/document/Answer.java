package com.peerlearn.forum.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("answers")
public class Answer {
    @Id
    private String id;
    @Indexed
    private String questionId;
    private String content;
    private Long authorId;
    private LocalDateTime createdAt;
    private boolean accepted;
    private int votes;
    /** Comptes ayant deja vote : un seul vote par personne. */
    private Set<Long> voterIds;
}
