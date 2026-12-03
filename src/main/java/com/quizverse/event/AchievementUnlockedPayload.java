package com.quizverse.event;

public record AchievementUnlockedPayload(String username, String code, String name, String description, String icon) {
}
