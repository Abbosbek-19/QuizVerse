package com.quizverse.service;

import com.quizverse.domain.*;
import com.quizverse.game.SoloGame;
import com.quizverse.game.Standing;
import com.quizverse.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

/** All database writes produced by games (rooms, players, sessions and results). */
@Service
@Transactional
public class GameRecordService {

    private final GameRoomRepository rooms;
    private final RoomPlayerRepository roomPlayers;
    private final GameSessionRepository sessions;
    private final UserRepository users;
    private final QuizRepository quizzes;

    public GameRecordService(GameRoomRepository rooms, RoomPlayerRepository roomPlayers,
                             GameSessionRepository sessions, UserRepository users, QuizRepository quizzes) {
        this.rooms = rooms;
        this.roomPlayers = roomPlayers;
        this.sessions = sessions;
        this.users = users;
        this.quizzes = quizzes;
    }

    public Long createRoom(String code, Long hostId, Long quizId, Category category, Difficulty difficulty,
                           int questionCount, int maxPlayers) {
        User host = users.getReferenceById(hostId);
        Quiz quiz = quizId == null ? null : quizzes.getReferenceById(quizId);
        GameRoom room = rooms.save(new GameRoom(code, host, quiz, category, difficulty, questionCount, maxPlayers));
        roomPlayers.save(new RoomPlayer(room, host));
        return room.getId();
    }

    public void addPlayer(Long roomId, Long userId) {
        RoomPlayer rp = roomPlayers.findByRoomIdAndUserId(roomId, userId)
                .orElseGet(() -> new RoomPlayer(rooms.getReferenceById(roomId), users.getReferenceById(userId)));
        rp.setLeftAt(null);
        roomPlayers.save(rp);
    }

    public void markPlayerLeft(Long roomId, Long userId) {
        roomPlayers.findByRoomIdAndUserId(roomId, userId).ifPresent(rp -> rp.setLeftAt(Instant.now()));
    }

    public void updateHost(Long roomId, Long userId) {
        rooms.findById(roomId).ifPresent(r -> r.setHost(users.getReferenceById(userId)));
    }

    public void markRoomStarted(Long roomId) {
        rooms.findById(roomId).ifPresent(r -> {
            r.setStatus(RoomStatus.IN_PROGRESS);
            r.setStartedAt(Instant.now());
        });
    }

    public void updateRoomStatus(Long roomId, RoomStatus status) {
        rooms.findById(roomId).ifPresent(r -> {
            r.setStatus(status);
            if (status == RoomStatus.FINISHED || status == RoomStatus.CLOSED) r.setFinishedAt(Instant.now());
        });
    }

    /** Rooms live in memory, so after a restart any unfinished room in the database is stale. */
    public int closeOrphanedRooms() {
        return rooms.updateStatuses(EnumSet.of(RoomStatus.WAITING, RoomStatus.IN_PROGRESS), RoomStatus.CLOSED);
    }

    /** Persists a completed solo game and returns the session id. */
    public Long saveSolo(SoloGame game) {
        Quiz quiz = game.getQuizId() == null ? null : quizzes.findById(game.getQuizId()).orElse(null);
        GameSession session = new GameSession(GameMode.SOLO, null, quiz, game.getCategory(), game.getDifficulty(),
                game.getTotalQuestions(), game.getStartedAt());
        session.addResult(new GameResult(users.getReferenceById(game.getUserId()), game.getScore(),
                game.getCorrectCount(), game.getTotalQuestions(), game.getBestStreak(),
                game.averageResponseMs(), 1, false));
        return sessions.save(session).getId();
    }

    /** Persists a finished multiplayer game with one result per player. */
    public Long saveMultiplayer(Long roomId, Long quizId, Category category, Difficulty difficulty, Instant startedAt,
                                List<Standing> standings, int questionsAsked) {
        GameRoom room = rooms.findById(roomId).orElse(null);
        Quiz quiz = quizId == null ? null : quizzes.findById(quizId).orElse(null);
        GameSession session = new GameSession(GameMode.MULTIPLAYER, room, quiz, category, difficulty,
                questionsAsked, startedAt == null ? Instant.now() : startedAt);
        for (Standing s : standings) {
            session.addResult(new GameResult(users.getReferenceById(s.userId()), s.score(), s.correct(),
                    questionsAsked, s.bestStreak(), s.avgResponseMs(), s.placement(), s.winner()));
        }
        Long id = sessions.save(session).getId();
        if (room != null) {
            room.setStatus(RoomStatus.FINISHED);
            room.setFinishedAt(Instant.now());
        }
        return id;
    }
}
