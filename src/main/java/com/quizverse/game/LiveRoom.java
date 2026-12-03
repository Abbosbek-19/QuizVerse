package com.quizverse.game;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.scoring.ScoringStrategy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;

/**
 * In-memory state of a multiplayer room.
 * <p>
 * Thread-safety: every read/write of mutable state happens while holding this object's monitor
 * ({@code synchronized (room)}) in {@link GameEngine} / room service. WebSocket messages for one room are
 * therefore applied one at a time, while different rooms progress fully in parallel.
 */
public class LiveRoom {

    private final String code;
    private final Long roomId;
    private final Category category;
    private final Difficulty difficulty;
    private final Long quizId;
    private final String quizTitle;
    private final int questionCount;
    private final int maxPlayers;
    private final ScoringStrategy strategy;
    private final Instant createdAt = Instant.now();

    private final Map<String, LivePlayer> players = new LinkedHashMap<>();
    private String hostUsername;
    private RoomPhase phase = RoomPhase.WAITING;
    private List<LiveQuestion> questions = List.of();
    private int questionIndex = -1;
    private long questionStartedAtMs;
    private Instant startedAt;
    private ScheduledFuture<?> pendingTask;
    private volatile long lastActivityMs = System.currentTimeMillis();

    public LiveRoom(String code, Long roomId, Category category, Difficulty difficulty, Long quizId, String quizTitle,
                    int questionCount, int maxPlayers, ScoringStrategy strategy, String hostUsername) {
        this.code = code;
        this.roomId = roomId;
        this.category = category;
        this.difficulty = difficulty;
        this.quizId = quizId;
        this.quizTitle = quizTitle;
        this.questionCount = questionCount;
        this.maxPlayers = maxPlayers;
        this.strategy = strategy;
        this.hostUsername = hostUsername;
    }

    // ------------------------------------------------------------------ players

    public synchronized LivePlayer player(String username) {
        return players.get(username);
    }

    public synchronized boolean hasPlayer(String username) {
        return players.containsKey(username);
    }

    public synchronized void addPlayer(LivePlayer player) {
        players.putIfAbsent(player.getUsername(), player);
        touch();
    }

    public synchronized void removePlayer(String username) {
        players.remove(username);
        touch();
    }

    public synchronized int playerCount() {
        return players.size();
    }

    public synchronized List<LivePlayer> players() {
        return new ArrayList<>(players.values());
    }

    public synchronized List<LivePlayer> connectedPlayers() {
        return players.values().stream().filter(LivePlayer::isConnected).toList();
    }

    /** Picks a new host when the current one leaves. Returns the new host or null when nobody is left. */
    public synchronized String reassignHost() {
        hostUsername = players.values().stream()
                .filter(LivePlayer::isConnected).map(LivePlayer::getUsername).findFirst()
                .orElse(players.isEmpty() ? null : players.keySet().iterator().next());
        return hostUsername;
    }

    public synchronized boolean allConnectedAnswered() {
        List<LivePlayer> connected = connectedPlayers();
        return !connected.isEmpty() && connected.stream().allMatch(p -> p.hasAnswered(questionIndex));
    }

    // ------------------------------------------------------------------ views

    public synchronized RoomState snapshot(String message) {
        QuestionView current = null;
        if (phase == RoomPhase.QUESTION && questionIndex >= 0) {
            long limitMs = strategy.timeLimitSeconds() * 1000L;
            long remaining = Math.max(0, limitMs - (System.currentTimeMillis() - questionStartedAtMs));
            current = questions.get(questionIndex).toView(questionIndex, questions.size(),
                    strategy.timeLimitSeconds(), remaining);
        }
        return new RoomState(code, hostUsername, phase, topic(), difficulty.getDisplayName(), questionCount,
                maxPlayers, strategy.timeLimitSeconds(), playerViews(false), current, message);
    }

    public synchronized List<PlayerView> playerViews(boolean sortByScore) {
        List<LivePlayer> list = new ArrayList<>(players.values());
        if (sortByScore) {
            list.sort(Comparator.comparingInt(LivePlayer::getScore).reversed()
                    .thenComparing(Comparator.comparingInt(LivePlayer::getCorrect).reversed()));
        }
        return list.stream().map(p -> PlayerView.of(p, hostUsername, questionIndex)).toList();
    }

    public String topic() {
        if (quizTitle != null) return quizTitle;
        return category == null ? "Mixed categories" : category.getDisplayName();
    }

    public void touch() {
        lastActivityMs = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ accessors (call while holding the lock)

    public String getCode() { return code; }
    public Long getRoomId() { return roomId; }
    public Category getCategory() { return category; }
    public Difficulty getDifficulty() { return difficulty; }
    public Long getQuizId() { return quizId; }
    public int getQuestionCount() { return questionCount; }
    public int getMaxPlayers() { return maxPlayers; }
    public ScoringStrategy getStrategy() { return strategy; }
    public Instant getCreatedAt() { return createdAt; }
    public long getLastActivityMs() { return lastActivityMs; }
    public synchronized String getHostUsername() { return hostUsername; }
    public synchronized RoomPhase getPhase() { return phase; }
    public synchronized void setPhase(RoomPhase phase) { this.phase = phase; touch(); }
    public synchronized List<LiveQuestion> getQuestions() { return questions; }
    public synchronized void setQuestions(List<LiveQuestion> questions) { this.questions = List.copyOf(questions); }
    public synchronized int getQuestionIndex() { return questionIndex; }
    public synchronized void setQuestionIndex(int questionIndex) { this.questionIndex = questionIndex; }
    public synchronized long getQuestionStartedAtMs() { return questionStartedAtMs; }
    public synchronized void setQuestionStartedAtMs(long ms) { this.questionStartedAtMs = ms; }
    public synchronized Instant getStartedAt() { return startedAt; }
    public synchronized void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public synchronized void replacePendingTask(ScheduledFuture<?> task) {
        cancelPendingTask();
        this.pendingTask = task;
    }

    public synchronized void cancelPendingTask() {
        if (pendingTask != null) {
            pendingTask.cancel(false);
            pendingTask = null;
        }
    }
}
