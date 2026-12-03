package com.quizverse.game;

/** In-memory state of one player inside a {@link LiveRoom}. Guarded by the room's monitor. */
public class LivePlayer {

    private final Long userId;
    private final String username;
    private final String displayName;
    private final String avatarColor;

    /** Number of open WebSocket sessions (a player may have more than one tab). */
    private int connections;
    private boolean everConnected;
    private int score;
    private int correct;
    private int streak;
    private int bestStreak;
    private long totalResponseMs;

    // current round
    private int answeredIndex = -1;
    private Long lastOptionId;
    private boolean lastCorrect;
    private int lastPoints;

    public LivePlayer(Long userId, String username, String displayName, String avatarColor) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.avatarColor = avatarColor;
    }

    void connect() {
        connections++;
        everConnected = true;
    }

    void disconnect() {
        connections = Math.max(0, connections - 1);
    }

    void dropAllConnections() {
        connections = 0;
    }

    void recordAnswer(int questionIndex, Long optionId, boolean isCorrect, int points, long responseMs) {
        answeredIndex = questionIndex;
        lastOptionId = optionId;
        lastCorrect = isCorrect;
        lastPoints = points;
        score += points;
        totalResponseMs += responseMs;
        if (isCorrect) {
            correct++;
        }
    }

    void recordMissed(int questionIndex, long timeLimitMs) {
        answeredIndex = questionIndex;
        lastOptionId = null;
        lastCorrect = false;
        lastPoints = 0;
        streak = 0;
        totalResponseMs += timeLimitMs;
    }

    /** Updates the streak before scoring and returns the new value. */
    int nextStreak(boolean isCorrect) {
        streak = isCorrect ? streak + 1 : 0;
        bestStreak = Math.max(bestStreak, streak);
        return streak;
    }

    boolean hasAnswered(int questionIndex) {
        return answeredIndex == questionIndex;
    }

    long averageResponseMs(int questionsAsked) {
        return questionsAsked == 0 ? 0 : totalResponseMs / questionsAsked;
    }

    public boolean isConnected() { return connections > 0; }
    public boolean isEverConnected() { return everConnected; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getAvatarColor() { return avatarColor; }
    public int getScore() { return score; }
    public int getCorrect() { return correct; }
    public int getStreak() { return streak; }
    public int getBestStreak() { return bestStreak; }
    public Long getLastOptionId() { return lastOptionId; }
    public boolean isLastCorrect() { return lastCorrect; }
    public int getLastPoints() { return lastPoints; }
}
