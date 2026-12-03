package com.quizverse.event;

import java.util.List;

/** Payload of {@link GameEventType#GAME_FINISHED}: a session was persisted for these users. */
public record GameFinishedPayload(Long sessionId, List<Long> userIds) {
}
