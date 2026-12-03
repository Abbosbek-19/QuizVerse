package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "room_players",
        uniqueConstraints = @UniqueConstraint(name = "uq_room_players", columnNames = {"room_id", "user_id"}))
public class RoomPlayer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private GameRoom room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    protected RoomPlayer() {
    }

    public RoomPlayer(GameRoom room, User user) {
        this.room = room;
        this.user = user;
    }

    @PrePersist
    void onCreate() {
        if (joinedAt == null) joinedAt = Instant.now();
    }

    public Long getId() { return id; }
    public GameRoom getRoom() { return room; }
    public User getUser() { return user; }
    public Instant getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Instant joinedAt) { this.joinedAt = joinedAt; }
    public Instant getLeftAt() { return leftAt; }
    public void setLeftAt(Instant leftAt) { this.leftAt = leftAt; }
}
