package com.quizverse.event;

import jakarta.annotation.PostConstruct;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/** Observer that pushes "achievement unlocked" toasts to the specific user over WebSocket. */
@Component
public class NotificationListener implements GameEventListener {

    private final GameEventPublisher publisher;
    private final SimpMessagingTemplate messaging;

    public NotificationListener(GameEventPublisher publisher, SimpMessagingTemplate messaging) {
        this.publisher = publisher;
        this.messaging = messaging;
    }

    @PostConstruct
    void register() {
        publisher.subscribe(this);
    }

    @Override
    public boolean supports(GameEventType type) {
        return type == GameEventType.ACHIEVEMENT_UNLOCKED;
    }

    @Override
    public void onEvent(GameEvent event) {
        if (event.payload() instanceof AchievementUnlockedPayload p) {
            messaging.convertAndSendToUser(p.username(), "/queue/notifications", p);
        }
    }
}
