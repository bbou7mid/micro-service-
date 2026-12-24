package com.peerlearn.profile.model;

import jakarta.persistence.*;

@Entity
@Table(name = "profile_subject",
        uniqueConstraints = @UniqueConstraint(columnNames = {"profile_id", "course_id", "subject_type"}))
public class ProfileSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference vers MS3 (Course.id) : pas de cle etrangere inter-services. */
    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", nullable = false)
    private SubjectType type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id")
    private StudentProfile profile;

    protected ProfileSubject() {}

    public ProfileSubject(StudentProfile profile, Long courseId, SubjectType type) {
        this.profile = profile;
        this.courseId = courseId;
        this.type = type;
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public SubjectType getType() { return type; }
    public StudentProfile getProfile() { return profile; }
}
