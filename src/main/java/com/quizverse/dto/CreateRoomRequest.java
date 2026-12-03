package com.quizverse.dto;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Room settings. {@code category == null} means "Mixed"; {@code quizId} plays one specific quiz. */
public record CreateRoomRequest(Category category,
                                @NotNull Difficulty difficulty,
                                @Min(5) @Max(20) int questionCount,
                                @Min(2) @Max(8) int maxPlayers,
                                Long quizId) {
}
