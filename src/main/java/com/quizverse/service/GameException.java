package com.quizverse.service;

/** A request that breaks a game rule (room full, not the host, game already started ...). */
public class GameException extends RuntimeException {
    public GameException(String message) {
        super(message);
    }
}
