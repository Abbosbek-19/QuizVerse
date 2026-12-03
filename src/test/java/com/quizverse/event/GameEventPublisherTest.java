package com.quizverse.event;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GameEventPublisherTest {

    @Test
    void deliversOnlySupportedEventsAndIsolatesFailingListeners() {
        GameEventPublisher publisher = new GameEventPublisher();
        List<GameEventType> received = new ArrayList<>();

        publisher.subscribe(new GameEventListener() {
            public boolean supports(GameEventType type) { return true; }
            public void onEvent(GameEvent event) { throw new IllegalStateException("boom"); }
        });
        publisher.subscribe(new GameEventListener() {
            public boolean supports(GameEventType type) { return type.isRoomBroadcast(); }
            public void onEvent(GameEvent event) { received.add(event.type()); }
        });

        publisher.publish(GameEvent.room(GameEventType.PLAYER_JOINED, "ABC", null));
        publisher.publish(GameEvent.global(GameEventType.QUIZ_CREATED, 1L));

        assertThat(received).containsExactly(GameEventType.PLAYER_JOINED);
        assertThat(publisher.listenerCount()).isEqualTo(2);
    }
}
