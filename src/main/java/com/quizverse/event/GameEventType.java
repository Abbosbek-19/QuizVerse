package com.quizverse.event;

public enum GameEventType {
    // ---- broadcast to everyone in a multiplayer room ----
    PLAYER_JOINED(true),
    PLAYER_LEFT(true),
    HOST_CHANGED(true),
    GAME_STARTING(true),
    QUESTION_STARTED(true),
    PLAYER_ANSWERED(true),
    QUESTION_ENDED(true),
    GAME_OVER(true),
    ROOM_CLOSED(true),
    // ---- internal / per-user events ----
    GAME_FINISHED(false),
    QUIZ_CREATED(false),
    ACHIEVEMENT_UNLOCKED(false);

    private final boolean roomBroadcast;

    GameEventType(boolean roomBroadcast) {
        this.roomBroadcast = roomBroadcast;
    }

    public boolean isRoomBroadcast() {
        return roomBroadcast;
    }
}
