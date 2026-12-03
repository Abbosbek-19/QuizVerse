package com.quizverse.game;

import java.util.List;

/**
 * What a client sees for the current question. {@code remainingMs} is relative so that clients on
 * other computers with unsynchronised clocks still show the correct countdown.
 */
public record QuestionView(int index, int total, String text, List<OptionView> options,
                           int timeLimitSeconds, long remainingMs) {
}
