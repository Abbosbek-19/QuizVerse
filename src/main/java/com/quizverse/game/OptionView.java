package com.quizverse.game;

/** An answer option as sent to clients: never contains the "correct" flag. */
public record OptionView(Long id, String text) {
}
