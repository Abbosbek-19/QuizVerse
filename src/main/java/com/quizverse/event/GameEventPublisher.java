package com.quizverse.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Observer pattern subject. Game components publish events here without knowing who consumes them
 * (WebSocket broadcast, achievement engine, user notifications ...).
 * <p>
 * The listener list is a {@link CopyOnWriteArrayList}: events are published from many threads
 * (WebSocket inbound threads, timer threads, worker threads) while subscriptions are rare.
 */
@Component
public class GameEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(GameEventPublisher.class);

    private final List<GameEventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(GameEventListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(GameEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(GameEvent event) {
        for (GameEventListener listener : listeners) {
            if (!listener.supports(event.type())) continue;
            try {
                listener.onEvent(event);
            } catch (RuntimeException ex) {
                // one failing observer must never break the game loop or other observers
                log.error("Listener {} failed on {}", listener.getClass().getSimpleName(), event.type(), ex);
            }
        }
    }

    int listenerCount() {
        return listeners.size();
    }
}
