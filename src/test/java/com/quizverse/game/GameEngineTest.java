package com.quizverse.game;

import com.quizverse.config.GameSettings;
import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.event.GameEvent;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.event.GameEventType;
import com.quizverse.scoring.MediumScoringStrategy;
import com.quizverse.service.GameException;
import com.quizverse.service.GameRecordService;
import com.quizverse.service.QuestionSelectionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GameEngineTest {

    private final RoomRegistry registry = new RoomRegistry();
    private final GameEventPublisher events = mock(GameEventPublisher.class);
    private final QuestionSelectionService selection = mock(QuestionSelectionService.class);
    private final GameRecordService records = mock(GameRecordService.class);
    private ScheduledExecutorService scheduler;
    private ExecutorService workers;
    private GameEngine engine;
    private LiveRoom room;

    @BeforeEach
    void setUp() {
        scheduler = Executors.newScheduledThreadPool(2);
        workers = Executors.newFixedThreadPool(2);
        engine = new GameEngine(registry, events, selection, records, scheduler, workers,
                new GameSettings(2, 2, 1, 1, 20, 30));
        room = new LiveRoom("ABC123", 1L, Category.SCIENCE, Difficulty.MEDIUM, null, null, 2, 8,
                new MediumScoringStrategy(), "alice");
        room.addPlayer(new LivePlayer(1L, "alice", "Alice", "#fff"));
        room.addPlayer(new LivePlayer(2L, "bob", "Bob", "#fff"));
        registry.register(room);
        when(selection.forCategory(any(), any(), anyInt())).thenReturn(SoloGameTest.questions(2));
        when(records.saveMultiplayer(any(), any(), any(), any(), any(), any(), anyInt())).thenReturn(42L);
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdownNow();
        workers.shutdownNow();
    }

    @Test
    void onlyTheHostCanStart() {
        engine.connect("ABC123", "alice");
        engine.connect("ABC123", "bob");
        assertThatThrownBy(() -> engine.start("ABC123", "bob")).isInstanceOf(GameException.class)
                .hasMessageContaining("host");
    }

    @Test
    void needsTwoConnectedPlayers() {
        engine.connect("ABC123", "alice");
        assertThatThrownBy(() -> engine.start("ABC123", "alice")).hasMessageContaining("2 connected players");
    }

    @Test
    void fullGameRunsAndPersistsResults() throws Exception {
        engine.connect("ABC123", "alice");
        engine.connect("ABC123", "bob");
        engine.start("ABC123", "alice");
        assertThat(room.getPhase()).isEqualTo(RoomPhase.COUNTDOWN);

        for (int q = 0; q < 2; q++) {
            awaitPhase(RoomPhase.QUESTION, q);
            long correct = q * 10L + 2;
            engine.answer("ABC123", "alice", correct);          // right
            engine.answer("ABC123", "alice", correct + 1);      // second answer ignored
            engine.answer("ABC123", "bob", correct + 1);        // wrong -> everyone answered -> ends early
            assertThat(room.getPhase()).isIn(RoomPhase.REVIEW, RoomPhase.FINISHED);
        }
        awaitPhase(RoomPhase.FINISHED, 1);

        assertThat(room.player("alice").getCorrect()).isEqualTo(2);
        assertThat(room.player("bob").getScore()).isZero();
        verify(records, timeout(2000)).saveMultiplayer(eq(1L), isNull(), eq(Category.SCIENCE), eq(Difficulty.MEDIUM),
                any(), argThat(s -> s.get(0).username().equals("alice") && s.get(0).winner()), eq(2));

        ArgumentCaptor<GameEvent> captor = ArgumentCaptor.forClass(GameEvent.class);
        verify(events, timeout(2000).atLeastOnce()).publish(captor.capture());
        assertThat(captor.getAllValues()).extracting(GameEvent::type)
                .contains(GameEventType.GAME_STARTING, GameEventType.QUESTION_STARTED,
                        GameEventType.QUESTION_ENDED, GameEventType.GAME_OVER, GameEventType.GAME_FINISHED);
    }

    @Test
    void questionPayloadNeverRevealsTheAnswer() throws Exception {
        engine.connect("ABC123", "alice");
        engine.connect("ABC123", "bob");
        engine.start("ABC123", "alice");
        awaitPhase(RoomPhase.QUESTION, 0);
        ArgumentCaptor<GameEvent> captor = ArgumentCaptor.forClass(GameEvent.class);
        verify(events, atLeastOnce()).publish(captor.capture());
        GameEvent started = captor.getAllValues().stream()
                .filter(e -> e.type() == GameEventType.QUESTION_STARTED).findFirst().orElseThrow();
        assertThat(started.payload()).isInstanceOf(QuestionView.class);
    }

    @Test
    void disconnectedPlayerKeepsScoreAndGameContinues() throws Exception {
        engine.connect("ABC123", "alice");
        engine.connect("ABC123", "bob");
        engine.start("ABC123", "alice");
        awaitPhase(RoomPhase.QUESTION, 0);
        engine.answer("ABC123", "bob", 2L);
        engine.disconnect("ABC123", "bob");
        engine.answer("ABC123", "alice", 3L); // only connected player answered -> question ends
        assertThat(room.getPhase()).isEqualTo(RoomPhase.REVIEW);
        assertThat(room.player("bob").getScore()).isPositive();
    }

    @Test
    void everyoneLeavingTheLobbyClosesTheRoom() {
        engine.connect("ABC123", "alice");
        engine.leave("ABC123", "bob");
        engine.leave("ABC123", "alice");
        assertThat(registry.find("ABC123")).isEmpty();
        assertThat(room.getPhase()).isEqualTo(RoomPhase.CLOSED);
    }

    @Test
    void hostLeavingTransfersHost() {
        engine.connect("ABC123", "alice");
        engine.connect("ABC123", "bob");
        engine.leave("ABC123", "alice");
        assertThat(room.getHostUsername()).isEqualTo("bob");
    }

    @Test
    void standingsShareThePlacementOnTies() {
        LivePlayer a = new LivePlayer(1L, "a", "A", "#fff");
        LivePlayer b = new LivePlayer(2L, "b", "B", "#fff");
        LivePlayer c = new LivePlayer(3L, "c", "C", "#fff");
        a.recordAnswer(0, 1L, true, 100, 1000);
        b.recordAnswer(0, 1L, true, 100, 1000);
        List<Standing> standings = GameEngine.computeStandings(List.of(c, b, a), 1);
        assertThat(standings).extracting(Standing::placement).containsExactly(1, 1, 3);
        assertThat(standings).filteredOn(Standing::winner).hasSize(2);
        assertThat(standings.get(2).winner()).isFalse();
    }

    private void awaitPhase(RoomPhase phase, int questionIndex) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (room.getPhase() == phase && room.getQuestionIndex() == questionIndex) return;
            Thread.sleep(50);
        }
        throw new AssertionError("Room never reached " + phase + " for question " + questionIndex
                + " (was " + room.getPhase() + "/" + room.getQuestionIndex() + ")");
    }
}
