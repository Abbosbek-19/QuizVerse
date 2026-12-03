package com.quizverse.dto;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;

import java.time.Instant;

/** Read-only projection of a quiz for list views (no questions / answers). */
public record QuizSummary(Long id, String title, String description, Category category, Difficulty difficulty,
                          String authorUsername, String authorDisplayName, Long questionCount,
                          boolean featured, boolean publicQuiz, Instant createdAt) {
}
