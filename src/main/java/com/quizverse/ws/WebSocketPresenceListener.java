package com.quizverse.ws;

import com.quizverse.game.GameEngine;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/** Graceful handling of dropped connections: the engine keeps scores and moves the game on. */
@Component
public class WebSocketPresenceListener {

    private final RoomSessionTracker tracker;
    private final GameEngine engine;

    public WebSocketPresenceListener(RoomSessionTracker tracker, GameEngine engine) {
        this.tracker = tracker;
        this.engine = engine;
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        tracker.remove(event.getSessionId())
                .ifPresent(m -> engine.disconnect(m.roomCode(), m.username()));
    }
}
