package com.quizverse.service;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.dto.SoloStartRequest;
import com.quizverse.event.GameEvent;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.event.GameEventType;
import com.quizverse.event.GameFinishedPayload;
import com.quizverse.game.AnswerFeedback;
import com.quizverse.game.LiveQuestion;
import com.quizverse.game.QuestionView;
import com.quizverse.game.SoloGame;
import com.quizverse.repository.QuizRepository;
import com.quizverse.scoring.ScoringStrategy;
import com.quizverse.scoring.ScoringStrategyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Solo mode: games live in a {@link ConcurrentHashMap} (many players play at the same time),
 * questions are served one at a time, answers are validated and scored on the server, and
 * finished games are saved to the database.
 */
@Service
public class SoloGameService {

    static final Set<Integer> ALLOWED_COUNTS = Set.of(10, 15, 20);

    private final ConcurrentMap<String, SoloGame> games = new ConcurrentHashMap<>();
    private final QuestionSelectionService questionSelection;
    private final ScoringStrategyFactory strategies;
    private final GameRecordService records;
    private final QuizRepository quizzes;
    private final UserService users;
    private final GameEventPublisher events;
    private final Clock clock;

    public SoloGameService(QuestionSelectionService questionSelection, ScoringStrategyFactory strategies,
                           GameRecordService records, QuizRepository quizzes, UserService users,
                           GameEventPublisher events, Clock clock) {
        this.questionSelection = questionSelection;
        this.strategies = strategies;
        this.records = records;
        this.quizzes = quizzes;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    public SoloGame start(String username, SoloStartRequest request) {
        var user = users.require(username);
        Category category = request.category();
        Difficulty difficulty = request.difficulty() == null ? Difficulty.MEDIUM : request.difficulty();
        String title;
        Long quizId = null;
        List<LiveQuestion> questions;

        if (request.quizId() != null) {
            var quiz = quizzes.findSummary(request.quizId())
                    .orElseThrow(() -> new NotFoundException("Quiz not found"));
            if (!quiz.publicQuiz() && !quiz.authorUsername().equals(user.getUsername())) {
                throw new AccessDeniedException("This quiz is private");
            }
            quizId = quiz.id();
            category = quiz.category();
            difficulty = quiz.difficulty();
            title = quiz.title();
            questions = questionSelection.forQuiz(quizId, 0);
        } else {
            int count = ALLOWED_COUNTS.contains(request.questionCount()) ? request.questionCount() : 10;
            title = (category == null ? "Mixed" : category.getDisplayName()) + " · " + difficulty.getDisplayName();
            questions = questionSelection.forCategory(category, difficulty, count);
        }

        ScoringStrategy strategy = strategies.forDifficulty(difficulty);
        SoloGame game = new SoloGame(user.getId(), user.getUsername(), category, difficulty, quizId, title,
                questions, strategy, clock.millis());
        games.put(game.getId(), game);
        return game;
    }

    public SoloGame get(String gameId, String username) {
        SoloGame game = games.get(gameId);
        if (game == null) throw new NotFoundException("Game not found or already finished");
        if (!game.getUsername().equals(username)) throw new AccessDeniedException("Not your game");
        return game;
    }

    public QuestionView currentQuestion(String gameId, String username) {
        return get(gameId, username).currentQuestion(clock.millis());
    }

    /** Validates the answer; when it was the last question the game is persisted and removed. */
    public AnswerFeedback answer(String gameId, String username, Long optionId) {
        SoloGame game = get(gameId, username);
        AnswerFeedback feedback = game.answer(optionId, clock.millis());
        if (!feedback.finished()) return feedback;

        // remove first so a concurrent duplicate request cannot save the game twice
        if (!games.remove(gameId, game)) return feedback;
        Long sessionId = records.saveSolo(game);
        events.publish(GameEvent.global(GameEventType.GAME_FINISHED,
                new GameFinishedPayload(sessionId, List.of(game.getUserId()))));
        return feedback.withSessionId(sessionId);
    }

    /** Drops games that were abandoned (browser closed mid-game). */
    public int removeIdleGames(long maxIdleMs) {
        long now = clock.millis();
        int before = games.size();
        games.values().removeIf(g -> now - g.getLastActivityMs() > maxIdleMs);
        return before - games.size();
    }

    public int activeGames() {
        return games.size();
    }
}
