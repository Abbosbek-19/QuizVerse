package com.quizverse.service;

import com.quizverse.domain.Achievement;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.GameMode;
import com.quizverse.domain.UserAchievement;
import com.quizverse.dto.AchievementView;
import com.quizverse.dto.UserStats;
import com.quizverse.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Predicate;

/** Awards achievements based on a player's history. Each rule is a predicate over {@link Progress}. */
@Service
public class AchievementService {

    /** Everything the rules need, gathered with a handful of aggregate queries. */
    public record Progress(long gamesPlayed, long totalPoints, long multiplayerGames, long wins,
                           long perfectGames, long hardHeroGames, long fastGames, long quizzesCreated) {
    }

    static final Map<String, Predicate<Progress>> RULES = Map.ofEntries(
            Map.entry("FIRST_GAME", p -> p.gamesPlayed() >= 1),
            Map.entry("TEN_GAMES", p -> p.gamesPlayed() >= 10),
            Map.entry("POINTS_5K", p -> p.totalPoints() >= 5_000),
            Map.entry("POINTS_25K", p -> p.totalPoints() >= 25_000),
            Map.entry("FIRST_WIN", p -> p.wins() >= 1),
            Map.entry("FIVE_WINS", p -> p.wins() >= 5),
            Map.entry("SOCIAL_PLAYER", p -> p.multiplayerGames() >= 5),
            Map.entry("PERFECT_SCORE", p -> p.perfectGames() >= 1),
            Map.entry("HARD_HERO", p -> p.hardHeroGames() >= 1),
            Map.entry("SPEED_DEMON", p -> p.fastGames() >= 1),
            Map.entry("QUIZ_CREATOR", p -> p.quizzesCreated() >= 1)
    );

    private final AchievementRepository achievements;
    private final UserAchievementRepository userAchievements;
    private final GameResultRepository results;
    private final QuizRepository quizzes;
    private final UserRepository users;
    private final LeaderboardService leaderboard;

    public AchievementService(AchievementRepository achievements, UserAchievementRepository userAchievements,
                              GameResultRepository results, QuizRepository quizzes, UserRepository users,
                              LeaderboardService leaderboard) {
        this.achievements = achievements;
        this.userAchievements = userAchievements;
        this.results = results;
        this.quizzes = quizzes;
        this.users = users;
        this.leaderboard = leaderboard;
    }

    /** Checks every rule the user has not met yet and stores newly earned achievements. */
    @Transactional
    public List<AchievementView> evaluate(Long userId) {
        Set<String> owned = userAchievements.findCodesForUser(userId);
        Progress progress = null;
        List<AchievementView> unlocked = new ArrayList<>();
        for (Achievement a : achievements.findAllByOrderByIdAsc()) {
            Predicate<Progress> rule = RULES.get(a.getCode());
            if (rule == null || owned.contains(a.getCode())) continue;
            if (progress == null) progress = progressFor(userId); // computed lazily, only once
            if (rule.test(progress)) {
                UserAchievement ua = userAchievements.save(new UserAchievement(users.getReferenceById(userId), a));
                unlocked.add(new AchievementView(a.getCode(), a.getName(), a.getDescription(), a.getIcon(),
                        true, ua.getEarnedAt()));
            }
        }
        return unlocked;
    }

    Progress progressFor(Long userId) {
        UserStats stats = leaderboard.statsFor(userId);
        return new Progress(stats.gamesPlayed(), stats.totalPoints(),
                results.countByUserAndMode(userId, GameMode.MULTIPLAYER), stats.wins(),
                results.countPerfectGames(userId),
                results.countGamesWithAccuracy(userId, Difficulty.HARD, 70),
                results.countFastAccurateGames(userId, 3_000),
                quizzes.countByAuthorId(userId));
    }

    /** All achievements with an "earned" flag, for the profile page. */
    @Transactional(readOnly = true)
    public List<AchievementView> allFor(Long userId) {
        Map<String, UserAchievement> earned = new HashMap<>();
        for (UserAchievement ua : userAchievements.findForUser(userId)) {
            earned.put(ua.getAchievement().getCode(), ua);
        }
        List<AchievementView> list = new ArrayList<>();
        for (Achievement a : achievements.findAllByOrderByIdAsc()) {
            UserAchievement ua = earned.get(a.getCode());
            list.add(new AchievementView(a.getCode(), a.getName(), a.getDescription(), a.getIcon(),
                    ua != null, ua == null ? null : ua.getEarnedAt()));
        }
        list.sort(Comparator.comparing(AchievementView::earned).reversed());
        return list;
    }

    @Transactional(readOnly = true)
    public List<AchievementView> recentFor(Long userId, int limit) {
        return userAchievements.findRecentForUser(userId, PageRequest.of(0, limit)).stream()
                .map(ua -> new AchievementView(ua.getAchievement().getCode(), ua.getAchievement().getName(),
                        ua.getAchievement().getDescription(), ua.getAchievement().getIcon(), true, ua.getEarnedAt()))
                .toList();
    }
}
