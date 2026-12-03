package com.quizverse.game;

/** Result of one solo answer, revealed only after the answer was submitted (or time ran out). */
public record AnswerFeedback(boolean correct, boolean timedOut, Long selectedOptionId, Long correctOptionId,
                             int points, int totalScore, int streak, int correctCount,
                             int answered, int total, boolean finished, Long sessionId) {

    public AnswerFeedback withSessionId(Long id) {
        return new AnswerFeedback(correct, timedOut, selectedOptionId, correctOptionId, points, totalScore,
                streak, correctCount, answered, total, finished, id);
    }
}
