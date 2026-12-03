package com.quizverse.dto;

public record LeaderboardEntry(int rank, Long userId, String username, String displayName, String avatarColor,
                               long totalScore, long gamesPlayed, long wins, int highestScore) {

    public String initials() {
        return Initials.of(displayName, username);
    }

    public int winRate() {
        return gamesPlayed == 0 ? 0 : (int) Math.round(wins * 100.0 / gamesPlayed);
    }
}
