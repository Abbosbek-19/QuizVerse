package com.quizverse.game;

public record RoundResult(String username, String displayName, Long selectedOptionId, boolean correct, int points) {
}
