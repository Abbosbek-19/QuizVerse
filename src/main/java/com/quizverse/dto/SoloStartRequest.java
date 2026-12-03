package com.quizverse.dto;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;

/** {@code category == null} means "Mixed"; when {@code quizId} is set the whole quiz is played. */
public record SoloStartRequest(Category category, Difficulty difficulty, int questionCount, Long quizId) {
}
