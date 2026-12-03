package com.quizverse.service;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.User;
import com.quizverse.dto.SoloStartRequest;
import com.quizverse.event.GameEvent;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.event.GameEventType;
import com.quizverse.game.AnswerFeedback;
import com.quizverse.game.SoloGame;
import com.quizverse.game.SoloGameTest;
import com.quizverse.repository.QuizRepository;
import com.quizverse.scoring.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SoloGameServiceTest {

    @Mock QuestionSelectionService selection;
    @Mock GameRecordService records;
    @Mock QuizRepository quizzes;
    @Mock UserService users;
    @Mock GameEventPublisher events;

    private SoloGameService service;

    @BeforeEach
    void setUp() {
        var factory = new ScoringStrategyFactory(List.of(new EasyScoringStrategy(), new MediumScoringStrategy(),
                new HardScoringStrategy()));
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        service = new SoloGameService(selection, factory, records, quizzes, users, events, clock);
        User alice = new User("alice", "a@x.io", "hash", "Alice");
        ReflectionTestUtils.setField(alice, "id", 7L);
        lenient().when(users.require("alice")).thenReturn(alice);
    }

    @Test
    void invalidQuestionCountFallsBackToTen() {
        when(selection.forCategory(Category.HISTORY, Difficulty.HARD, 10)).thenReturn(SoloGameTest.questions(10));
        SoloGame game = service.start("alice", new SoloStartRequest(Category.HISTORY, Difficulty.HARD, 999, null));
        assertThat(game.getTotalQuestions()).isEqualTo(10);
        assertThat(game.getTimeLimitSeconds()).isEqualTo(12);
    }

    @Test
    void finishingAGameSavesItAndNotifiesObservers() {
        when(selection.forCategory(isNull(), eq(Difficulty.EASY), eq(10))).thenReturn(SoloGameTest.questions(1));
        when(records.saveSolo(any())).thenReturn(99L);
        SoloGame game = service.start("alice", new SoloStartRequest(null, Difficulty.EASY, 10, null));

        service.currentQuestion(game.getId(), "alice");
        AnswerFeedback feedback = service.answer(game.getId(), "alice", 2L);

        assertThat(feedback.finished()).isTrue();
        assertThat(feedback.sessionId()).isEqualTo(99L);
        verify(records).saveSolo(game);
        verify(events).publish(argThat((GameEvent e) -> e.type() == GameEventType.GAME_FINISHED));
        assertThatThrownBy(() -> service.get(game.getId(), "alice")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void playersCannotTouchSomebodyElsesGame() {
        when(selection.forCategory(any(), any(), anyInt())).thenReturn(SoloGameTest.questions(2));
        SoloGame game = service.start("alice", new SoloStartRequest(Category.SCIENCE, Difficulty.MEDIUM, 10, null));
        assertThatThrownBy(() -> service.currentQuestion(game.getId(), "mallory"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void idleGamesAreCleanedUp() {
        when(selection.forCategory(any(), any(), anyInt())).thenReturn(SoloGameTest.questions(2));
        service.start("alice", new SoloStartRequest(Category.SCIENCE, Difficulty.MEDIUM, 10, null));
        assertThat(service.removeIdleGames(60_000)).isZero();
        assertThat(service.removeIdleGames(-1)).isEqualTo(1);
        assertThat(service.activeGames()).isZero();
    }
}
