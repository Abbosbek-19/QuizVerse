package com.quizverse.game;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.scoring.EasyScoringStrategy;
import com.quizverse.service.GameException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class SoloGameTest {

    public static List<LiveQuestion> questions(int n) {
        return java.util.stream.IntStream.range(0, n).mapToObj(i -> new LiveQuestion((long) i, "Q" + i,
                List.of(new OptionView(i * 10L + 1, "a"), new OptionView(i * 10L + 2, "b"),
                        new OptionView(i * 10L + 3, "c"), new OptionView(i * 10L + 4, "d")),
                i * 10L + 2)).toList();
    }

    private SoloGame game;

    @BeforeEach
    void setUp() {
        game = new SoloGame(1L, "alice", Category.SCIENCE, Difficulty.EASY, null, "t",
                questions(3), new EasyScoringStrategy(), 0);
    }

    @Test
    void questionViewNeverContainsTheCorrectAnswer() {
        QuestionView view = game.currentQuestion(1_000);
        assertThat(view.toString()).doesNotContain("correct");
        assertThat(view.remainingMs()).isEqualTo(20_000);
        assertThat(game.currentQuestion(6_000).remainingMs()).isEqualTo(15_000);
    }

    @Test
    void correctAnswerScoresAndBuildsStreak() {
        game.currentQuestion(0);
        AnswerFeedback first = game.answer(2L, 0);
        assertThat(first.correct()).isTrue();
        assertThat(first.points()).isEqualTo(150);
        assertThat(first.correctOptionId()).isEqualTo(2L);

        game.currentQuestion(100);
        AnswerFeedback second = game.answer(12L, 100);
        assertThat(second.streak()).isEqualTo(2);
        assertThat(second.totalScore()).isEqualTo(300);
    }

    @Test
    void lateAnswerIsTreatedAsTimeout() {
        game.currentQuestion(0);
        AnswerFeedback feedback = game.answer(2L, 20_000 + SoloGame.GRACE_MS + 1);
        assertThat(feedback.timedOut()).isTrue();
        assertThat(feedback.correct()).isFalse();
        assertThat(feedback.points()).isZero();
    }

    @Test
    void optionFromAnotherQuestionIsRejected() {
        game.currentQuestion(0);
        assertThatThrownBy(() -> game.answer(12L, 10)).isInstanceOf(GameException.class);
    }

    @Test
    void cannotAnswerBeforeQuestionWasServed() {
        assertThatThrownBy(() -> game.answer(2L, 0)).isInstanceOf(GameException.class);
    }

    @Test
    void gameFinishesAfterLastQuestion() {
        for (int i = 0; i < 3; i++) {
            game.currentQuestion(i * 1000L);
            AnswerFeedback f = game.answer(null, i * 1000L + 500);
            assertThat(f.finished()).isEqualTo(i == 2);
        }
        assertThat(game.isFinished()).isTrue();
        assertThatThrownBy(() -> game.currentQuestion(10_000)).isInstanceOf(GameException.class);
    }

    @Test
    void concurrentDuplicateAnswersAreCountedOnce() throws Exception {
        game.currentQuestion(0);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger accepted = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 8; i++) {
            pool.submit(() -> {
                start.await();
                if (game.answer(2L, 100).answered() == 1) accepted.incrementAndGet();
                return null;
            });
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        // synchronized methods: exactly one thread answered question #1; the rest failed or hit question #2
        assertThat(accepted.get()).isEqualTo(1);
    }
}
