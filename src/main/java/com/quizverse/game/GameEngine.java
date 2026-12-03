package com.quizverse.game;

import com.quizverse.config.GameSettings;
import com.quizverse.domain.RoomStatus;
import com.quizverse.event.GameEvent;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.event.GameEventType;
import com.quizverse.event.GameFinishedPayload;
import com.quizverse.scoring.ScoreContext;
import com.quizverse.service.GameException;
import com.quizverse.service.GameRecordService;
import com.quizverse.service.NotFoundException;
import com.quizverse.service.QuestionSelectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Drives multiplayer games in real time.
 * <p>
 * <b>Multithreading:</b> player actions arrive on WebSocket inbound threads, timers fire on the
 * {@code gameScheduler} pool and database writes run on the {@code gameTaskExecutor} pool.
 * Every state change for a room happens inside {@code synchronized (room)}, which serialises events
 * of one room while separate rooms run concurrently. Scheduled tasks carry the question index they
 * were created for, so a timer that fires after the question was already closed early is ignored.
 * <p>
 * <b>Observer:</b> the engine never talks to WebSockets directly; it publishes {@link GameEvent}s and
 * listeners decide what to do (broadcast to clients, evaluate achievements ...).
 */
@Component
public class GameEngine {

    private static final Logger log = LoggerFactory.getLogger(GameEngine.class);

    /** Answers arriving slightly after the deadline (network latency) are still accepted. */
    static final long ANSWER_GRACE_MS = 750;
    /** How long a player who lost the connection in the lobby is kept (page reloads). */
    static final long LOBBY_RECONNECT_GRACE_MS = 8_000;
    /** A player who joined via HTTP but never opened the WebSocket is removed after this delay. */
    static final long FIRST_CONNECT_TIMEOUT_MS = 30_000;

    private final RoomRegistry registry;
    private final GameEventPublisher events;
    private final QuestionSelectionService questionSelection;
    private final GameRecordService records;
    private final ScheduledExecutorService scheduler;
    private final ExecutorService workers;
    private final GameSettings settings;

    public GameEngine(RoomRegistry registry, GameEventPublisher events, QuestionSelectionService questionSelection,
                      GameRecordService records,
                      @Qualifier("gameScheduler") ScheduledExecutorService scheduler,
                      @Qualifier("gameTaskExecutor") ExecutorService workers,
                      GameSettings settings) {
        this.registry = registry;
        this.events = events;
        this.questionSelection = questionSelection;
        this.records = records;
        this.scheduler = scheduler;
        this.workers = workers;
        this.settings = settings;
    }

    // =====================================================================  connection lifecycle

    /** A player's WebSocket subscribed to the room. Returns the full state for that player. */
    public RoomState connect(String code, String username) {
        LiveRoom room = require(code);
        synchronized (room) {
            LivePlayer player = room.player(username);
            if (player == null) {
                throw new GameException("You are not a member of this room");
            }
            boolean wasConnected = player.isConnected();
            player.connect();
            room.touch();
            if (!wasConnected) {
                broadcast(room, GameEventType.PLAYER_JOINED, room.snapshot(player.getDisplayName() + " joined"));
            }
            return room.snapshot(null);
        }
    }

    /** Current snapshot of a room. */
    public RoomState state(String code) {
        return require(code).snapshot(null);
    }

    /** Lobby membership changed through HTTP (player joined the room). */
    public void lobbyChanged(LiveRoom room, String message) {
        synchronized (room) {
            broadcast(room, GameEventType.PLAYER_JOINED, room.snapshot(message));
        }
    }

    /** Removes a player who joined through HTTP but never opened a WebSocket connection. */
    public void scheduleFirstConnectCheck(String code, String username) {
        scheduler.schedule(() -> safely(() -> {
            LiveRoom room = registry.find(code).orElse(null);
            if (room == null) return;
            synchronized (room) {
                LivePlayer p = room.player(username);
                if (p != null && !p.isEverConnected() && room.getPhase() == RoomPhase.WAITING) {
                    removeFromLobby(room, p, p.getDisplayName() + " did not connect");
                }
            }
        }), FIRST_CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS);
    }

    /** A WebSocket session closed (tab closed, network lost, page reload ...). */
    public void disconnect(String code, String username) {
        LiveRoom room = registry.find(code).orElse(null);
        if (room == null) return;
        synchronized (room) {
            LivePlayer player = room.player(username);
            if (player == null) return;
            player.disconnect();
            if (player.isConnected()) return; // another tab of the same player is still open
            handleLostPlayer(room, player, player.getDisplayName() + " disconnected", false);
        }
    }

    /** The player clicked "Leave room". */
    public void leave(String code, String username) {
        LiveRoom room = registry.find(code).orElse(null);
        if (room == null) return;
        synchronized (room) {
            LivePlayer player = room.player(username);
            if (player == null) return;
            player.dropAllConnections();
            handleLostPlayer(room, player, player.getDisplayName() + " left the room", true);
        }
    }

    private void handleLostPlayer(LiveRoom room, LivePlayer player, String message, boolean immediate) {
        switch (room.getPhase()) {
            case WAITING -> {
                if (immediate) {
                    removeFromLobby(room, player, message);
                } else {
                    broadcast(room, GameEventType.PLAYER_LEFT, room.snapshot(message));
                    String code = room.getCode();
                    String username = player.getUsername();
                    scheduler.schedule(() -> safely(() -> removeIfStillDisconnected(code, username)),
                            LOBBY_RECONNECT_GRACE_MS, TimeUnit.MILLISECONDS);
                }
            }
            case COUNTDOWN, QUESTION, REVIEW -> {
                // keep the player's score; the game continues for everybody else
                transferHostIfNeeded(room, player);
                broadcast(room, GameEventType.PLAYER_LEFT, room.snapshot(message));
                if (room.connectedPlayers().isEmpty()) {
                    finish(room, "All players left the game");
                } else if (room.getPhase() == RoomPhase.QUESTION && room.allConnectedAnswered()) {
                    endQuestion(room, room.getQuestionIndex());
                }
            }
            case FINISHED -> broadcast(room, GameEventType.PLAYER_LEFT, room.snapshot(message));
            case CLOSED -> { }
        }
    }

    private void removeIfStillDisconnected(String code, String username) {
        LiveRoom room = registry.find(code).orElse(null);
        if (room == null) return;
        synchronized (room) {
            LivePlayer p = room.player(username);
            if (p != null && !p.isConnected() && room.getPhase() == RoomPhase.WAITING) {
                removeFromLobby(room, p, p.getDisplayName() + " left the room");
            }
        }
    }

    private void removeFromLobby(LiveRoom room, LivePlayer player, String message) {
        room.removePlayer(player.getUsername());
        Long roomId = room.getRoomId();
        Long userId = player.getUserId();
        workers.submit(() -> safely(() -> records.markPlayerLeft(roomId, userId)));
        if (room.playerCount() == 0) {
            close(room, "Everyone left the room");
            return;
        }
        if (transferHostIfNeeded(room, player)) {
            message = message + " · " + room.getHostUsername() + " is now the host";
        }
        broadcast(room, GameEventType.PLAYER_LEFT, room.snapshot(message));
    }

    private boolean transferHostIfNeeded(LiveRoom room, LivePlayer leaving) {
        if (!leaving.getUsername().equals(room.getHostUsername())) return false;
        String newHost = room.reassignHost();
        if (newHost == null || newHost.equals(leaving.getUsername())) return false;
        LivePlayer host = room.player(newHost);
        Long roomId = room.getRoomId();
        workers.submit(() -> safely(() -> records.updateHost(roomId, host.getUserId())));
        broadcast(room, GameEventType.HOST_CHANGED, Map.of("host", newHost));
        return true;
    }

    // =====================================================================  game flow

    /** Host starts the game: questions are loaded and the countdown begins. */
    public void start(String code, String username) {
        LiveRoom room = require(code);
        synchronized (room) {
            if (room.getPhase() != RoomPhase.WAITING) throw new GameException("The game has already started");
            if (!username.equals(room.getHostUsername())) throw new GameException("Only the host can start the game");
            if (room.connectedPlayers().size() < 2) {
                throw new GameException("At least 2 connected players are needed to start");
            }
            // players that are not connected at start time are dropped from the lobby
            for (LivePlayer p : room.players()) {
                if (!p.isConnected()) room.removePlayer(p.getUsername());
            }
            List<LiveQuestion> questions = room.getQuizId() != null
                    ? questionSelection.forQuiz(room.getQuizId(), room.getQuestionCount())
                    : questionSelection.forCategory(room.getCategory(), room.getDifficulty(), room.getQuestionCount());
            room.setQuestions(questions);
            room.setQuestionIndex(-1);
            room.setStartedAt(Instant.now());
            room.setPhase(RoomPhase.COUNTDOWN);

            Long roomId = room.getRoomId();
            workers.submit(() -> safely(() -> records.markRoomStarted(roomId)));

            int countdown = settings.countdownSeconds();
            broadcast(room, GameEventType.GAME_STARTING,
                    Map.of("countdown", countdown, "totalQuestions", questions.size(), "state", room.snapshot(null)));
            room.replacePendingTask(scheduler.schedule(() -> safely(() -> nextQuestion(room)),
                    countdown, TimeUnit.SECONDS));
            log.info("Room {} started with {} players and {} questions", code, room.playerCount(), questions.size());
        }
    }

    void nextQuestion(LiveRoom room) {
        synchronized (room) {
            RoomPhase phase = room.getPhase();
            if (phase != RoomPhase.COUNTDOWN && phase != RoomPhase.REVIEW) return;
            int next = room.getQuestionIndex() + 1;
            List<LiveQuestion> questions = room.getQuestions();
            if (next >= questions.size()) {
                finish(room, null);
                return;
            }
            int limitSeconds = room.getStrategy().timeLimitSeconds();
            room.setQuestionIndex(next);
            room.setQuestionStartedAtMs(System.currentTimeMillis());
            room.setPhase(RoomPhase.QUESTION);
            broadcast(room, GameEventType.QUESTION_STARTED,
                    questions.get(next).toView(next, questions.size(), limitSeconds, limitSeconds * 1000L));
            room.replacePendingTask(scheduler.schedule(() -> safely(() -> endQuestion(room, next)),
                    limitSeconds * 1000L + 250, TimeUnit.MILLISECONDS));
        }
    }

    /** Server-side answer validation and scoring. Correctness is only revealed when the question ends. */
    public void answer(String code, String username, Long optionId) {
        LiveRoom room = require(code);
        synchronized (room) {
            if (room.getPhase() != RoomPhase.QUESTION) return; // late click after the question closed
            LivePlayer player = room.player(username);
            if (player == null) throw new GameException("You are not playing in this room");
            int index = room.getQuestionIndex();
            if (player.hasAnswered(index)) return; // only the first answer counts
            LiveQuestion question = room.getQuestions().get(index);
            if (!question.hasOption(optionId)) throw new GameException("Invalid answer option");

            long limitMs = room.getStrategy().timeLimitSeconds() * 1000L;
            long elapsed = System.currentTimeMillis() - room.getQuestionStartedAtMs();
            if (elapsed > limitMs + ANSWER_GRACE_MS) return;
            long responseMs = Math.min(elapsed, limitMs);

            boolean correct = optionId.equals(question.correctOptionId());
            int streak = player.nextStreak(correct);
            int points = room.getStrategy().score(
                    new ScoreContext(correct, responseMs, room.getStrategy().timeLimitSeconds(), streak));
            player.recordAnswer(index, optionId, correct, points, responseMs);
            room.touch();

            long answered = room.players().stream().filter(p -> p.hasAnswered(index)).count();
            broadcast(room, GameEventType.PLAYER_ANSWERED, Map.of("username", username,
                    "answered", answered, "players", room.connectedPlayers().size()));

            if (room.allConnectedAnswered()) {
                endQuestion(room, index); // everybody answered: no need to wait for the timer
            }
        }
    }

    void endQuestion(LiveRoom room, int index) {
        synchronized (room) {
            if (room.getPhase() != RoomPhase.QUESTION || room.getQuestionIndex() != index) return; // stale timer
            room.cancelPendingTask();
            long limitMs = room.getStrategy().timeLimitSeconds() * 1000L;
            List<RoundResult> results = new ArrayList<>();
            for (LivePlayer p : room.players()) {
                if (!p.hasAnswered(index)) p.recordMissed(index, limitMs);
                results.add(new RoundResult(p.getUsername(), p.getDisplayName(), p.getLastOptionId(),
                        p.isLastCorrect(), p.getLastPoints()));
            }
            room.setPhase(RoomPhase.REVIEW);
            LiveQuestion question = room.getQuestions().get(index);
            int review = settings.reviewSeconds();
            broadcast(room, GameEventType.QUESTION_ENDED, new QuestionEndedPayload(index, room.getQuestions().size(),
                    question.correctOptionId(), question.optionText(question.correctOptionId()),
                    results, room.playerViews(true), review));
            room.replacePendingTask(scheduler.schedule(() -> safely(() -> nextQuestion(room)),
                    review, TimeUnit.SECONDS));
        }
    }

    private void finish(LiveRoom room, String reason) {
        synchronized (room) {
            if (room.getPhase() == RoomPhase.FINISHED || room.getPhase() == RoomPhase.CLOSED) return;
            room.cancelPendingTask();
            room.setPhase(RoomPhase.FINISHED);

            int asked = Math.min(room.getQuestionIndex() + 1, room.getQuestions().size());
            List<Standing> standings = computeStandings(room.players(), asked);
            List<String> winners = standings.stream().filter(Standing::winner).map(Standing::username).toList();
            broadcast(room, GameEventType.GAME_OVER, new GameOverPayload(standings, winners, reason));

            Long roomId = room.getRoomId();
            if (asked == 0) {
                workers.submit(() -> safely(() -> records.updateRoomStatus(roomId, RoomStatus.CLOSED)));
                return;
            }
            var quizId = room.getQuizId();
            var category = room.getCategory();
            var difficulty = room.getDifficulty();
            var startedAt = room.getStartedAt();
            // persist off the game thread, then notify observers (achievements etc.)
            workers.submit(() -> safely(() -> {
                Long sessionId = records.saveMultiplayer(roomId, quizId, category, difficulty, startedAt, standings, asked);
                events.publish(GameEvent.global(GameEventType.GAME_FINISHED,
                        new GameFinishedPayload(sessionId, standings.stream().map(Standing::userId).toList())));
            }));
            log.info("Room {} finished. Winner(s): {}", room.getCode(), winners);
        }
    }

    /** Sorts by score, then correct answers. Equal players share a placement. */
    static List<Standing> computeStandings(List<LivePlayer> players, int asked) {
        List<LivePlayer> sorted = new ArrayList<>(players);
        sorted.sort(Comparator.comparingInt(LivePlayer::getScore).reversed()
                .thenComparing(Comparator.comparingInt(LivePlayer::getCorrect).reversed())
                .thenComparing(LivePlayer::getUsername));
        List<Standing> standings = new ArrayList<>();
        int placement = 0;
        LivePlayer previous = null;
        for (int i = 0; i < sorted.size(); i++) {
            LivePlayer p = sorted.get(i);
            if (previous == null || p.getScore() != previous.getScore() || p.getCorrect() != previous.getCorrect()) {
                placement = i + 1;
            }
            boolean winner = placement == 1 && p.getScore() > 0;
            standings.add(new Standing(placement, p.getUserId(), p.getUsername(), p.getDisplayName(),
                    p.getAvatarColor(), p.getScore(), p.getCorrect(), asked, p.getBestStreak(),
                    p.averageResponseMs(asked), winner, p.isConnected()));
            previous = p;
        }
        return standings;
    }

    public void close(LiveRoom room, String reason) {
        synchronized (room) {
            if (room.getPhase() == RoomPhase.CLOSED) return;
            room.cancelPendingTask();
            boolean wasFinished = room.getPhase() == RoomPhase.FINISHED;
            room.setPhase(RoomPhase.CLOSED);
            broadcast(room, GameEventType.ROOM_CLOSED, Map.of("reason", reason));
            registry.remove(room.getCode());
            if (!wasFinished) {
                Long roomId = room.getRoomId();
                workers.submit(() -> safely(() -> records.updateRoomStatus(roomId, RoomStatus.CLOSED)));
            }
        }
    }

    /**
     * Called periodically by the cleanup task: closes idle lobbies, forgets finished rooms and
     * ends games nobody is connected to any more.
     */
    public int cleanup(long nowMs) {
        long idleMs = settings.roomIdleMinutes() * 60_000L;
        int removed = 0;
        for (LiveRoom room : registry.all()) {
            synchronized (room) {
                long idle = nowMs - room.getLastActivityMs();
                switch (room.getPhase()) {
                    case WAITING -> {
                        if (idle > idleMs || room.connectedPlayers().isEmpty() && idle > 60_000) {
                            close(room, "Room expired after inactivity");
                            removed++;
                        }
                    }
                    case FINISHED -> {
                        if (idle > 5 * 60_000L) {
                            registry.remove(room.getCode());
                            removed++;
                        }
                    }
                    case COUNTDOWN, QUESTION, REVIEW -> {
                        if (room.connectedPlayers().isEmpty() && idle > 60_000) {
                            finish(room, "Game abandoned");
                        }
                    }
                    case CLOSED -> {
                        registry.remove(room.getCode());
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    // =====================================================================  helpers

    private LiveRoom require(String code) {
        return registry.find(code).orElseThrow(() -> new NotFoundException("Room " + code + " does not exist"));
    }

    private void broadcast(LiveRoom room, GameEventType type, Object payload) {
        events.publish(GameEvent.room(type, room.getCode(), payload));
    }

    private static void safely(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException ex) {
            log.error("Game task failed", ex);
        }
    }
}
