package com.quizverse.scoring;

import com.quizverse.domain.Difficulty;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves the {@link ScoringStrategy} for a difficulty. Spring injects every strategy bean,
 * so adding a new difficulty only requires a new strategy class.
 */
@Component
public class ScoringStrategyFactory {

    private final Map<Difficulty, ScoringStrategy> strategies;

    public ScoringStrategyFactory(List<ScoringStrategy> strategyBeans) {
        EnumMap<Difficulty, ScoringStrategy> map = new EnumMap<>(Difficulty.class);
        for (ScoringStrategy strategy : strategyBeans) {
            map.put(strategy.difficulty(), strategy);
        }
        for (Difficulty d : Difficulty.values()) {
            if (!map.containsKey(d)) {
                throw new IllegalStateException("No scoring strategy registered for " + d);
            }
        }
        this.strategies = Collections.unmodifiableMap(map);
    }

    public ScoringStrategy forDifficulty(Difficulty difficulty) {
        return strategies.get(difficulty);
    }
}
