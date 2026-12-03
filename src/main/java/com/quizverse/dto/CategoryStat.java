package com.quizverse.dto;

import com.quizverse.domain.Category;

public record CategoryStat(Category category, long quizCount, long questionCount, long plays) {
}
