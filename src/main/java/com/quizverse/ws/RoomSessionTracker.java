package com.quizverse.ws;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Remembers which room each WebSocket session belongs to, so a disconnect can be attributed. */
@Component
public class RoomSessionTracker {

    public record Membership(String roomCode, String username) {
    }

    private final Map<String, Membership> sessions = new ConcurrentHashMap<>();

    /** @return true if this session was not yet registered for the room */
    public boolean register(String sessionId, String roomCode, String username) {
        Membership previous = sessions.put(sessionId, new Membership(roomCode, username));
        return previous == null || !previous.roomCode().equals(roomCode);
    }

    public Optional<Membership> remove(String sessionId) {
        return Optional.ofNullable(sessions.remove(sessionId));
    }
}
