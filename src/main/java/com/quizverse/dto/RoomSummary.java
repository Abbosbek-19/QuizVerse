package com.quizverse.dto;

public record RoomSummary(String code, String hostUsername, String hostDisplayName, String topic,
                          String difficulty, int playerCount, int maxPlayers, int questionCount, String phase) {
}
