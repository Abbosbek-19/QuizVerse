package com.quizverse.game;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Singleton (Spring bean) registry of all live rooms, keyed by room code.
 * A {@link ConcurrentHashMap} allows rooms to be created, looked up and removed from many
 * request / WebSocket threads at once without global locking.
 */
@Component
public class RoomRegistry {

    private final ConcurrentMap<String, LiveRoom> rooms = new ConcurrentHashMap<>();

    /** Registers the room only if the code is still free (atomic). */
    public boolean register(LiveRoom room) {
        return rooms.putIfAbsent(room.getCode(), room) == null;
    }

    public Optional<LiveRoom> find(String code) {
        if (code == null) return Optional.empty();
        return Optional.ofNullable(rooms.get(code.trim().toUpperCase()));
    }

    public boolean contains(String code) {
        return rooms.containsKey(code);
    }

    public void remove(String code) {
        rooms.remove(code);
    }

    public Collection<LiveRoom> all() {
        return List.copyOf(rooms.values());
    }

    public int size() {
        return rooms.size();
    }
}
