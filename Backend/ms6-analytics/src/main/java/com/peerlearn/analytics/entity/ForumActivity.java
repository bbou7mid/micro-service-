package com.peerlearn.analytics.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "forum_activities",
        indexes = {
                @Index(name = "idx_fa_author", columnList = "author_id"),
                @Index(name = "idx_fa_course", columnList = "course_id"),
                @Index(name = "idx_fa_created_at", columnList = "created_at")
        })
public class ForumActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Post ID as String (MS7 uses MongoDB ObjectId) */
    @Column(name = "post_id", nullable = false, unique = true, length = 64)
    private String postId;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ForumActivity() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
