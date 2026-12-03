package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "game_results",
        uniqueConstraints = @UniqueConstraint(name = "uq_game_results", columnNames = {"session_id", "user_id"}))
public class GameResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private GameSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private int score;

    @Column(name = "correct_answers", nullable = false)
    private int correctAnswers;

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "best_streak", nullable = false)
    private int bestStreak;

    @Column(name = "avg_response_ms", nullable = false)
    private long avgResponseMs;

    @Column(nullable = false)
    private int placement = 1;

    @Column(nullable = false)
    private boolean winner;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected GameResult() {
    }

    public GameResult(User user, int score, int correctAnswers, int totalQuestions,
                      int bestStreak, long avgResponseMs, int placement, boolean winner) {
        this.user = user;
        this.score = score;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        this.bestStreak = bestStreak;
        this.avgResponseMs = avgResponseMs;
        this.placement = placement;
        this.winner = winner;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public int getAccuracyPercent() {
        return totalQuestions == 0 ? 0 : Math.round(correctAnswers * 100f / totalQuestions);
    }

    public Long getId() { return id; }
    public GameSession getSession() { return session; }
    void setSession(GameSession session) { this.session = session; }
    public User getUser() { return user; }
    public int getScore() { return score; }
    public int getCorrectAnswers() { return correctAnswers; }
    public int getTotalQuestions() { return totalQuestions; }
    public int getBestStreak() { return bestStreak; }
    public long getAvgResponseMs() { return avgResponseMs; }
    public int getPlacement() { return placement; }
    public boolean isWinner() { return winner; }
    public Instant getCreatedAt() { return createdAt; }
}
