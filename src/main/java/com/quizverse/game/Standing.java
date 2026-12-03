package com.quizverse.game;

/** Final placement of one player. */
public record Standing(int placement, Long userId, String username, String displayName, String avatarColor,
                       int score, int correct, int total, int bestStreak, long avgResponseMs,
                       boolean winner, boolean connected) {
}
