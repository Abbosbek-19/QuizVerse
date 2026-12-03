package com.quizverse.game;

public enum RoomPhase {
    /** Lobby: players are joining. */
    WAITING,
    /** "Get ready" countdown before the first question. */
    COUNTDOWN,
    /** A question is on screen and answers are accepted. */
    QUESTION,
    /** Correct answer and round scores are shown. */
    REVIEW,
    FINISHED,
    CLOSED
}
