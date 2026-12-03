package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;
import org.springframework.stereotype.Component;

/** Easy: generous timer, flat 100 points plus a small speed bonus, no streak multiplier. */
@Component
public class EasyScoringStrategy implements ScoringStrategy {

    static final int BASE = 100;
    static final int MAX_SPEED_BONUS = 50;

    @Override
    public Difficulty difficulty() { return Difficulty.EASY; }

    @Override
    public int timeLimitSeconds() { return 20; }

    @Override
    public int score(ScoreContext ctx) {
        if (!ctx.correct()) return 0;
        return BASE + (int) Math.round(MAX_SPEED_BONUS * speedFactor(ctx));
    }
}
