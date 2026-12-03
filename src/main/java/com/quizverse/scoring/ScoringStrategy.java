package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;

/**
 * Strategy pattern: each difficulty level defines its own time limit and point formula.
 * Solo and multiplayer games look up the strategy for the chosen difficulty via
 * {@link ScoringStrategyFactory} and never branch on difficulty themselves.
 */
public interface ScoringStrategy {

    Difficulty difficulty();

    /** Seconds a player has to answer one question. */
    int timeLimitSeconds();

    /** Points awarded for one answer (0 for wrong / timed-out answers). */
    int score(ScoreContext context);

    /** 1.0 for an instant answer, 0.0 when the full time was used. */
    default double speedFactor(ScoreContext context) {
        long limitMs = context.timeLimitSeconds() * 1000L;
        if (limitMs <= 0) return 0;
        double remaining = 1.0 - (double) Math.max(0, context.responseMillis()) / limitMs;
        return Math.max(0.0, Math.min(1.0, remaining));
    }
}
