package com.quizverse.event;

import jakarta.annotation.PostConstruct;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Observer that forwards room events to every client subscribed to {@code /topic/room/{code}}. */
@Component
public class RoomBroadcastListener implements GameEventListener {

    private final GameEventPublisher publisher;
    private final SimpMessagingTemplate messaging;

    public RoomBroadcastListener(GameEventPublisher publisher, SimpMessagingTemplate messaging) {
        this.publisher = publisher;
        this.messaging = messaging;
    }

    @PostConstruct
    void register() {
        publisher.subscribe(this);
    }

    @Override
    public boolean supports(GameEventType type) {
        return type.isRoomBroadcast();
    }

    @Override
    public void onEvent(GameEvent event) {
        if (event.roomCode() == null) return;
        messaging.convertAndSend("/topic/room/" + event.roomCode(),
                Map.of("type", event.type().name(),
                        "payload", event.payload() == null ? Map.of() : event.payload(),
                        "timestamp", event.timestamp().toEpochMilli()));
    }
}
