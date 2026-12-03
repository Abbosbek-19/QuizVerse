package com.quizverse.dto;

import java.time.Instant;

public record AchievementView(String code, String name, String description, String icon,
                              boolean earned, Instant earnedAt) {
}
