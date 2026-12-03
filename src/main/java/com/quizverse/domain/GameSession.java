package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One completed game (solo or multiplayer). Each participant gets a {@link GameResult}. */
@Entity
@Table(name = "game_sessions")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GameMode mode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private GameRoom room;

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

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GameResult> results = new ArrayList<>();

    protected GameSession() {
    }

    public GameSession(GameMode mode, GameRoom room, Quiz quiz, Category category, Difficulty difficulty,
                       int questionCount, Instant startedAt) {
        this.mode = mode;
        this.room = room;
        this.quiz = quiz;
        this.category = category;
        this.difficulty = difficulty;
        this.questionCount = questionCount;
        this.startedAt = startedAt;
    }

    @PrePersist
    void onCreate() {
        if (finishedAt == null) finishedAt = Instant.now();
    }

    public void addResult(GameResult result) {
        result.setSession(this);
        results.add(result);
    }

    public Long getId() { return id; }
    public GameMode getMode() { return mode; }
    public GameRoom getRoom() { return room; }
    public Quiz getQuiz() { return quiz; }
    public Category getCategory() { return category; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getQuestionCount() { return questionCount; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public List<GameResult> getResults() { return results; }
}
