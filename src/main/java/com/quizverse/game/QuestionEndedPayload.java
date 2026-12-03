package com.quizverse.game;

import java.util.List;

/** Sent when a multiplayer question closes: reveals the correct answer and round results. */
public record QuestionEndedPayload(int index, int total, Long correctOptionId, String correctText,
                                   List<RoundResult> results, List<PlayerView> leaderboard, int nextInSeconds) {
}
