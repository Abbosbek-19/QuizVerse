package com.quizverse.repository;

import com.quizverse.domain.Difficulty;
import com.quizverse.domain.GameMode;
import com.quizverse.domain.GameResult;
import com.quizverse.dto.ActivityItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GameResultRepository extends JpaRepository<GameResult, Long> {

    String ACTIVITY = "select new com.quizverse.dto.ActivityItem(u.username, u.displayName, u.avatarColor, r.score, "
            + "r.correctAnswers, r.totalQuestions, s.mode, s.category, s.difficulty, r.winner, r.placement, r.createdAt, "
            + "s.id, qz.title) from GameResult r join r.user u join r.session s left join s.quiz qz ";

    /** Global ranking: [userId, username, displayName, avatarColor, totalScore, games, wins, highestScore]. */
    @Query("select u.id, u.username, u.displayName, u.avatarColor, sum(r.score), count(r), "
            + "sum(case when r.winner = true then 1 else 0 end), max(r.score) "
            + "from GameResult r join r.user u "
            + "group by u.id, u.username, u.displayName, u.avatarColor "
            + "order by sum(r.score) desc, count(r) asc, u.username asc")
    List<Object[]> leaderboard(Pageable pageable);

    /** [games, totalScore, highestScore, wins, correct, totalQuestions, avgResponseMs] for one user. */
    @Query("select count(r), coalesce(sum(r.score), 0), coalesce(max(r.score), 0), "
            + "coalesce(sum(case when r.winner = true then 1 else 0 end), 0), "
            + "coalesce(sum(r.correctAnswers), 0), coalesce(sum(r.totalQuestions), 0), coalesce(avg(r.avgResponseMs), 0) "
            + "from GameResult r where r.user.id = :userId")
    List<Object[]> statsForUser(@Param("userId") Long userId);

    /** Number of players whose total score is strictly greater than the given score. */
    @Query(value = "select count(*) from (select user_id from game_results group by user_id "
            + "having sum(score) > :score) ahead", nativeQuery = true)
    long countPlayersAhead(@Param("score") long score);

    @Query(ACTIVITY + "order by r.createdAt desc")
    List<ActivityItem> recentActivity(Pageable pageable);

    @Query(ACTIVITY + "where u.id = :userId order by r.createdAt desc")
    List<ActivityItem> recentActivityForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("select r from GameResult r join fetch r.session s join fetch r.user u left join fetch s.quiz "
            + "where s.id = :sessionId and u.id = :userId")
    Optional<GameResult> findForSessionAndUser(@Param("sessionId") Long sessionId, @Param("userId") Long userId);

    @Query("select r from GameResult r join fetch r.user where r.session.id = :sessionId order by r.placement asc")
    List<GameResult> findBySession(@Param("sessionId") Long sessionId);

    // ----- queries used by achievement rules -----

    @Query("select count(r) from GameResult r where r.user.id = :userId and r.session.mode = :mode")
    long countByUserAndMode(@Param("userId") Long userId, @Param("mode") GameMode mode);

    @Query("select count(r) from GameResult r where r.user.id = :userId "
            + "and r.correctAnswers = r.totalQuestions and r.totalQuestions >= 10")
    long countPerfectGames(@Param("userId") Long userId);

    @Query("select count(r) from GameResult r where r.user.id = :userId and r.session.difficulty = :difficulty "
            + "and r.correctAnswers * 100 >= r.totalQuestions * :minAccuracy")
    long countGamesWithAccuracy(@Param("userId") Long userId, @Param("difficulty") Difficulty difficulty,
                                @Param("minAccuracy") int minAccuracy);

    @Query("select count(r) from GameResult r where r.user.id = :userId and r.totalQuestions >= 5 "
            + "and r.avgResponseMs > 0 and r.avgResponseMs < :maxMs and r.correctAnswers * 100 >= r.totalQuestions * 80")
    long countFastAccurateGames(@Param("userId") Long userId, @Param("maxMs") long maxMs);
}
