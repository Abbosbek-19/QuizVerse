package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** Persistent record of a multiplayer room. Live game state is held in memory by the game engine. */
@Entity
@Table(name = "game_rooms")
public class GameRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Difficulty difficulty;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "max_players", nullable = false)
    private int maxPlayers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.WAITING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected GameRoom() {
    }

    public GameRoom(String code, User host, Quiz quiz, Category category, Difficulty difficulty,
                    int questionCount, int maxPlayers) {
        this.code = code;
        this.host = host;
        this.quiz = quiz;
        this.category = category;
        this.difficulty = difficulty;
        this.questionCount = questionCount;
        this.maxPlayers = maxPlayers;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public User getHost() { return host; }
    public void setHost(User host) { this.host = host; }
    public Quiz getQuiz() { return quiz; }
    public Category getCategory() { return category; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getQuestionCount() { return questionCount; }
    public int getMaxPlayers() { return maxPlayers; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
}
