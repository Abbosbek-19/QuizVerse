package com.quizverse.game;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.scoring.ScoreContext;
import com.quizverse.scoring.ScoringStrategy;
import com.quizverse.service.GameException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * State of one running solo game. All timing is measured on the server, so a client cannot
 * cheat the timer, and the correct answer is revealed only after an answer is submitted.
 * Methods are {@code synchronized}: a double click or a retried request cannot answer twice.
 */
public class SoloGame {

    /** Network latency allowance on top of the official time limit. */
    static final long GRACE_MS = 1_500;

    private final String id = UUID.randomUUID().toString();
    private final Long userId;
    private final String username;
    private final Category category;
    private final Difficulty difficulty;
    private final Long quizId;
    private final String title;
    private final List<LiveQuestion> questions;
    private final ScoringStrategy strategy;
    private final Instant startedAt = Instant.now();

    private int index;
    private int score;
    private int correctCount;
    private int streak;
    private int bestStreak;
    private long totalResponseMs;
    private long servedAtMs = -1;
    private boolean finished;
    private volatile long lastActivityMs;

    public SoloGame(Long userId, String username, Category category, Difficulty difficulty, Long quizId, String title,
                    List<LiveQuestion> questions, ScoringStrategy strategy, long nowMs) {
        if (questions.isEmpty()) throw new GameException("No questions available");
        this.userId = userId;
        this.username = username;
        this.category = category;
        this.difficulty = difficulty;
        this.quizId = quizId;
        this.title = title;
        this.questions = List.copyOf(questions);
        this.strategy = strategy;
        this.lastActivityMs = nowMs;
    }

    /** Returns the current question and starts its timer the first time it is requested. */
    public synchronized QuestionView currentQuestion(long nowMs) {
        if (finished) throw new GameException("Game already finished");
        lastActivityMs = nowMs;
        if (servedAtMs < 0) servedAtMs = nowMs;
        long limitMs = strategy.timeLimitSeconds() * 1000L;
        long remaining = Math.max(0, limitMs - (nowMs - servedAtMs));
        return questions.get(index).toView(index, questions.size(), strategy.timeLimitSeconds(), remaining);
    }

    /**
     * Validates and scores an answer. {@code optionId == null} means the client's timer ran out.
     */
    public synchronized AnswerFeedback answer(Long optionId, long nowMs) {
        if (finished) throw new GameException("Game already finished");
        if (servedAtMs < 0) throw new GameException("Question has not been shown yet");
        LiveQuestion question = questions.get(index);
        if (optionId != null && !question.hasOption(optionId)) {
            throw new GameException("Option does not belong to the current question");
        }
        lastActivityMs = nowMs;
        long limitMs = strategy.timeLimitSeconds() * 1000L;
        long elapsed = nowMs - servedAtMs;
        boolean timedOut = optionId == null || elapsed > limitMs + GRACE_MS;
        boolean correct = !timedOut && optionId.equals(question.correctOptionId());

        streak = correct ? streak + 1 : 0;
        bestStreak = Math.max(bestStreak, streak);
        int points = strategy.score(new ScoreContext(correct, Math.min(elapsed, limitMs),
                strategy.timeLimitSeconds(), streak));
        score += points;
        if (correct) correctCount++;
        totalResponseMs += Math.min(elapsed, limitMs);

        index++;
        servedAtMs = -1;
        finished = index >= questions.size();
        return new AnswerFeedback(correct, timedOut, timedOut ? null : optionId, question.correctOptionId(),
                points, score, streak, correctCount, index, questions.size(), finished, null);
    }

    public long averageResponseMs() {
        return index == 0 ? 0 : totalResponseMs / index;
    }

    public String getId() { return id; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public Category getCategory() { return category; }
    public Difficulty getDifficulty() { return difficulty; }
    public Long getQuizId() { return quizId; }
    public String getTitle() { return title; }
    public int getTotalQuestions() { return questions.size(); }
    public int getTimeLimitSeconds() { return strategy.timeLimitSeconds(); }
    public Instant getStartedAt() { return startedAt; }
    public synchronized int getScore() { return score; }
    public synchronized int getCorrectCount() { return correctCount; }
    public synchronized int getBestStreak() { return bestStreak; }
    public synchronized int getAnswered() { return index; }
    public synchronized boolean isFinished() { return finished; }
    public long getLastActivityMs() { return lastActivityMs; }
}
