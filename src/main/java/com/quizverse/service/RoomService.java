package com.quizverse.service;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.User;
import com.quizverse.dto.CreateRoomRequest;
import com.quizverse.dto.RoomSummary;
import com.quizverse.game.*;
import com.quizverse.repository.GameRoomRepository;
import com.quizverse.repository.QuizRepository;
import com.quizverse.scoring.ScoringStrategyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/** Creating, joining and listing multiplayer rooms. The running game is handled by {@link GameEngine}. */
@Service
public class RoomService {

    private final RoomRegistry registry;
    private final RoomCodeGenerator codes;
    private final GameRoomRepository roomRepository;
    private final QuizRepository quizzes;
    private final UserService users;
    private final GameRecordService records;
    private final ScoringStrategyFactory strategies;
    private final GameEngine engine;

    public RoomService(RoomRegistry registry, RoomCodeGenerator codes, GameRoomRepository roomRepository,
                       QuizRepository quizzes, UserService users, GameRecordService records,
                       ScoringStrategyFactory strategies, GameEngine engine) {
        this.registry = registry;
        this.codes = codes;
        this.roomRepository = roomRepository;
        this.quizzes = quizzes;
        this.users = users;
        this.records = records;
        this.strategies = strategies;
        this.engine = engine;
    }

    public LiveRoom create(String username, CreateRoomRequest request) {
        User host = users.require(username);
        Category category = request.category();
        Difficulty difficulty = request.difficulty() == null ? Difficulty.MEDIUM : request.difficulty();
        int questionCount = clamp(request.questionCount(), 5, 20);
        int maxPlayers = clamp(request.maxPlayers(), 2, 8);
        String quizTitle = null;
        Long quizId = null;

        if (request.quizId() != null) {
            var quiz = quizzes.findSummary(request.quizId()).orElseThrow(() -> new NotFoundException("Quiz not found"));
            if (!quiz.publicQuiz() && !quiz.authorUsername().equals(host.getUsername())) {
                throw new AccessDeniedException("This quiz is private");
            }
            if (quiz.questionCount() == 0) throw new GameException("This quiz has no questions");
            quizId = quiz.id();
            quizTitle = quiz.title();
            category = quiz.category();
            difficulty = quiz.difficulty();
            questionCount = (int) Math.min(quiz.questionCount(), 50);
        }

        String code = codes.nextUnique(c -> registry.contains(c) || roomRepository.existsByCode(c));
        Long roomId = records.createRoom(code, host.getId(), quizId, category, difficulty, questionCount, maxPlayers);
        LiveRoom room = new LiveRoom(code, roomId, category, difficulty, quizId, quizTitle, questionCount, maxPlayers,
                strategies.forDifficulty(difficulty), host.getUsername());
        room.addPlayer(new LivePlayer(host.getId(), host.getUsername(), host.getDisplayName(), host.getAvatarColor()));
        if (!registry.register(room)) throw new IllegalStateException("Room code collision, please retry");
        engine.scheduleFirstConnectCheck(code, host.getUsername());
        return room;
    }

    /** Adds the user to the lobby (idempotent: re-joining your own room is fine). */
    public LiveRoom join(String username, String rawCode) {
        LiveRoom room = registry.find(rawCode)
                .orElseThrow(() -> new NotFoundException("No room with code " + rawCode));
        User user = users.require(username);
        synchronized (room) {
            if (room.hasPlayer(user.getUsername())) return room;
            if (room.getPhase() != RoomPhase.WAITING) throw new GameException("This game has already started");
            if (room.playerCount() >= room.getMaxPlayers()) throw new GameException("This room is full");
            room.addPlayer(new LivePlayer(user.getId(), user.getUsername(), user.getDisplayName(), user.getAvatarColor()));
            engine.lobbyChanged(room, user.getDisplayName() + " is joining");
        }
        records.addPlayer(room.getRoomId(), user.getId());
        engine.scheduleFirstConnectCheck(room.getCode(), user.getUsername());
        return room;
    }

    public LiveRoom require(String code) {
        return registry.find(code).orElseThrow(() -> new NotFoundException("No room with code " + code));
    }

    public List<RoomSummary> openRooms() {
        return registry.all().stream()
                .filter(r -> r.getPhase() == RoomPhase.WAITING)
                .sorted(Comparator.comparing(LiveRoom::getCreatedAt).reversed())
                .map(this::summary)
                .toList();
    }

    public List<RoomSummary> activeRooms() {
        return registry.all().stream()
                .filter(r -> r.getPhase() != RoomPhase.CLOSED && r.getPhase() != RoomPhase.FINISHED)
                .sorted(Comparator.comparing(LiveRoom::getCreatedAt).reversed())
                .map(this::summary)
                .toList();
    }

    public RoomSummary summary(LiveRoom room) {
        synchronized (room) {
            String host = room.getHostUsername();
            LivePlayer hostPlayer = host == null ? null : room.player(host);
            return new RoomSummary(room.getCode(), host, hostPlayer == null ? host : hostPlayer.getDisplayName(),
                    room.topic(), room.getDifficulty().getDisplayName(), room.playerCount(), room.getMaxPlayers(),
                    room.getQuestionCount(), room.getPhase().name());
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
