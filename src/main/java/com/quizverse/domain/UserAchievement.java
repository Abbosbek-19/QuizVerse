package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_achievements",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_achievements", columnNames = {"user_id", "achievement_id"}))
public class UserAchievement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "achievement_id", nullable = false)
    private Achievement achievement;

    @Column(name = "earned_at", nullable = false)
    private Instant earnedAt;

    protected UserAchievement() {
    }

    public UserAchievement(User user, Achievement achievement) {
        this.user = user;
        this.achievement = achievement;
    }

    @PrePersist
    void onCreate() {
        if (earnedAt == null) earnedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Achievement getAchievement() { return achievement; }
    public Instant getEarnedAt() { return earnedAt; }
}
