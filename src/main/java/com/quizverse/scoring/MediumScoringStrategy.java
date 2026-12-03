package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;
import org.springframework.stereotype.Component;

/** Medium: 150 base, bigger speed bonus and +10% per streak step (capped at +50%). */
@Component
public class MediumScoringStrategy implements ScoringStrategy {

    static final int BASE = 150;
    static final int MAX_SPEED_BONUS = 100;
    static final double STREAK_STEP = 0.10;
    static final int MAX_STREAK_STEPS = 5;

    @Override
    public Difficulty difficulty() { return Difficulty.MEDIUM; }

    @Override
    public int timeLimitSeconds() { return 15; }

    @Override
    public int score(ScoreContext ctx) {
        if (!ctx.correct()) return 0;
        double points = BASE + MAX_SPEED_BONUS * speedFactor(ctx);
        int steps = Math.min(Math.max(ctx.streak() - 1, 0), MAX_STREAK_STEPS);
        return (int) Math.round(points * (1 + steps * STREAK_STEP));
    }
}
