package com.quizverse.scoring;

/**
 * Everything a scoring strategy needs to know about one answer.
 *
 * @param correct          whether the chosen option was right
 * @param responseMillis   time between the question appearing and the answer arriving
 * @param timeLimitSeconds time allowed for the question
 * @param streak           consecutive correct answers including this one (0 when wrong)
 */
public record ScoreContext(boolean correct, long responseMillis, int timeLimitSeconds, int streak) {
}
