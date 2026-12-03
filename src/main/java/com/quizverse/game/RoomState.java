package com.quizverse.game;

import java.util.List;

/** Full snapshot of a room, sent when a client (re)connects and on lobby changes. */
public record RoomState(String code, String hostUsername, RoomPhase phase, String topic, String difficulty,
                        int questionCount, int maxPlayers, int timeLimitSeconds, List<PlayerView> players,
                        QuestionView currentQuestion, String message) {
}
