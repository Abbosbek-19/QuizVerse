package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScoringStrategyTest {

    private final EasyScoringStrategy easy = new EasyScoringStrategy();
    private final MediumScoringStrategy medium = new MediumScoringStrategy();
    private final HardScoringStrategy hard = new HardScoringStrategy();

    @Test
    void wrongAnswersNeverScore() {
        for (ScoringStrategy s : List.of(easy, medium, hard)) {
            assertThat(s.score(new ScoreContext(false, 100, s.timeLimitSeconds(), 0))).isZero();
        }
    }

    @Test
    void instantAnswerGetsFullSpeedBonus() {
        assertThat(easy.score(new ScoreContext(true, 0, 20, 1))).isEqualTo(150);
        assertThat(medium.score(new ScoreContext(true, 0, 15, 1))).isEqualTo(250);
        assertThat(hard.score(new ScoreContext(true, 0, 12, 1))).isEqualTo(400);
    }

    @Test
    void lastSecondAnswerGetsOnlyBasePoints() {
        assertThat(easy.score(new ScoreContext(true, 20_000, 20, 1))).isEqualTo(100);
        assertThat(hard.score(new ScoreContext(true, 12_000, 12, 1))).isEqualTo(200);
    }

    @Test
    void streakMultiplierOnlyForMediumAndHardAndIsCapped() {
        assertThat(easy.score(new ScoreContext(true, 20_000, 20, 5))).isEqualTo(100);
        assertThat(medium.score(new ScoreContext(true, 15_000, 15, 3))).isEqualTo(180);   // 150 * 1.2
        assertThat(hard.score(new ScoreContext(true, 12_000, 12, 3))).isEqualTo(280);     // 200 * 1.4
        assertThat(hard.score(new ScoreContext(true, 12_000, 12, 50))).isEqualTo(400);    // capped at x2
    }

    @Test
    void harderDifficultiesHaveShorterTimers() {
        assertThat(easy.timeLimitSeconds()).isGreaterThan(medium.timeLimitSeconds());
        assertThat(medium.timeLimitSeconds()).isGreaterThan(hard.timeLimitSeconds());
    }

    @Test
    void factoryResolvesEveryDifficulty() {
        ScoringStrategyFactory factory = new ScoringStrategyFactory(List.of(hard, easy, medium));
        for (Difficulty d : Difficulty.values()) {
            assertThat(factory.forDifficulty(d).difficulty()).isEqualTo(d);
        }
    }

    @Test
    void factoryFailsFastWhenAStrategyIsMissing() {
        assertThatThrownBy(() -> new ScoringStrategyFactory(List.of(easy)))
                .isInstanceOf(IllegalStateException.class);
    }
}
