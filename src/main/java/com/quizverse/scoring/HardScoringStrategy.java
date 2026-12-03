package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;
import org.springframework.stereotype.Component;

/** Hard: short timer, 200 base, speed bonus up to 200 and +20% per streak step (capped at x2). */
@Component
public class HardScoringStrategy implements ScoringStrategy {

    static final int BASE = 200;
    static final int MAX_SPEED_BONUS = 200;
    static final double STREAK_STEP = 0.20;
    static final int MAX_STREAK_STEPS = 5;

    @Override
    public Difficulty difficulty() { return Difficulty.HARD; }

    @Override
    public int timeLimitSeconds() { return 12; }

    @Override
    public int score(ScoreContext ctx) {
        if (!ctx.correct()) return 0;
        double points = BASE + MAX_SPEED_BONUS * speedFactor(ctx);
        int steps = Math.min(Math.max(ctx.streak() - 1, 0), MAX_STREAK_STEPS);
        return (int) Math.round(points * (1 + steps * STREAK_STEP));
    }
}
