package com.peerlearn.profile.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "student_profile")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference vers MS1 (Account.id) : pas de cle etrangere inter-services. */
    @Column(unique = true)
    private Long accountId;

    private String fullName;

    @Column(name = "study_level")
    private String level;

    /** Moyenne des evaluations recues (evenement SessionRated), 0 tant qu'aucune evaluation. */
    private double rating;

    private int ratingCount;

    @OneToMany(mappedBy = "profile")
    private List<ProfileSubject> subjects = new ArrayList<>();

    @OneToMany(mappedBy = "profile")
    private List<Availability> availabilities = new ArrayList<>();

    protected StudentProfile() {}

    public StudentProfile(Long accountId, String fullName, String level) {
        this.accountId = accountId;
        this.fullName = fullName;
        this.level = level;
    }

    /** Integre une note (1..5) dans la moyenne courante, arrondie a 2 decimales. */
    public void addRating(int value) {
        double total = rating * ratingCount + value;
        ratingCount++;
        rating = Math.round((total / ratingCount) * 100.0) / 100.0;
    }

    public Long getId() { return id; }
    public Long getAccountId() { return accountId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public double getRating() { return rating; }
    public int getRatingCount() { return ratingCount; }
    public List<ProfileSubject> getSubjects() { return subjects; }
    public List<Availability> getAvailabilities() { return availabilities; }
}
