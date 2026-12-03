package com.quizverse.event;

import java.time.Instant;

/**
 * An immutable event published through {@link GameEventPublisher}.
 *
 * @param type     what happened
 * @param roomCode multiplayer room the event belongs to (null for non-room events)
 * @param payload  event specific data (serialised to JSON for WebSocket clients)
 */
public record GameEvent(GameEventType type, String roomCode, Object payload, Instant timestamp) {

    public static GameEvent room(GameEventType type, String roomCode, Object payload) {
        return new GameEvent(type, roomCode, payload, Instant.now());
    }

    public static GameEvent global(GameEventType type, Object payload) {
        return new GameEvent(type, null, payload, Instant.now());
    }
}
