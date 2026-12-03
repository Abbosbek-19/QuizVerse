package com.quizverse.game;

import java.util.List;

/**
 * Immutable in-memory snapshot of a question used during a running game.
 * The correct option id stays on the server; clients only ever receive {@link QuestionView}.
 */
public record LiveQuestion(Long id, String text, List<OptionView> options, Long correctOptionId) {

    public LiveQuestion {
        options = List.copyOf(options);
    }

    public boolean hasOption(Long optionId) {
        return optionId != null && options.stream().anyMatch(o -> o.id().equals(optionId));
    }

    public String optionText(Long optionId) {
        return options.stream().filter(o -> o.id().equals(optionId)).map(OptionView::text).findFirst().orElse(null);
    }

    public QuestionView toView(int index, int total, int timeLimitSeconds, long remainingMs) {
        return new QuestionView(index, total, text, options, timeLimitSeconds, remainingMs);
    }
}
