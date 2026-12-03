package com.quizverse.event;

/** Observer pattern: an observer interested in some {@link GameEventType}s. */
public interface GameEventListener {

    boolean supports(GameEventType type);

    void onEvent(GameEvent event);
}
