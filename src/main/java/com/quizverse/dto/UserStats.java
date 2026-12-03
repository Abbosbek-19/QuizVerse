package com.quizverse.dto;

/** Aggregated statistics for one player (computed from game_results). */
public record UserStats(long gamesPlayed, long totalPoints, int highestScore, long wins,
                        long correctAnswers, long totalQuestions, long avgResponseMs, int rank) {

    public static UserStats empty() {
        return new UserStats(0, 0, 0, 0, 0, 0, 0, 0);
    }

    public int accuracy() {
        return totalQuestions == 0 ? 0 : (int) Math.round(correctAnswers * 100.0 / totalQuestions);
    }
}
