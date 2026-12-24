package com.peerlearn.forum.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Cours annonce par MS3 (CourseCreated), utile quand MS3 est arrete. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("known_courses")
public class KnownCourse {
    @Id
    private Long courseId;
    private String title;
}
