package com.quizverse.dto;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.GameMode;

import java.time.Instant;

public record ActivityItem(String username, String displayName, String avatarColor, int score, int correctAnswers,
                           int totalQuestions, GameMode mode, Category category, Difficulty difficulty,
                           boolean winner, int placement, Instant createdAt, Long sessionId, String quizTitle) {

    public String initials() {
        return Initials.of(displayName, username);
    }

    public String categoryLabel() {
        if (quizTitle != null) return quizTitle;
        return category == null ? "Mixed" : category.getDisplayName();
    }

    public int accuracy() {
        return totalQuestions == 0 ? 0 : Math.round(correctAnswers * 100f / totalQuestions);
    }
}
