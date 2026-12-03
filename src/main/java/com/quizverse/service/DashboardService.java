package com.quizverse.service;

import com.quizverse.dto.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Builds the dashboard. The widgets are independent of each other, so they are loaded
 * concurrently on the worker pool and joined at the end (the page waits for the slowest
 * query instead of the sum of all queries).
 */
@Service
public class DashboardService {

    public record Dashboard(List<QuizSummary> featured, List<RoomSummary> liveRooms, List<CategoryStat> categories,
                            List<LeaderboardEntry> topPlayers, List<ActivityItem> recentActivity, UserStats myStats) {
    }

    private final QuizService quizzes;
    private final LeaderboardService leaderboard;
    private final RoomService rooms;
    private final ExecutorService executor;

    public DashboardService(QuizService quizzes, LeaderboardService leaderboard, RoomService rooms,
                            @Qualifier("gameTaskExecutor") ExecutorService executor) {
        this.quizzes = quizzes;
        this.leaderboard = leaderboard;
        this.rooms = rooms;
        this.executor = executor;
    }

    public Dashboard load(Long userId) {
        var featured = CompletableFuture.supplyAsync(() -> quizzes.featured(6), executor);
        var categories = CompletableFuture.supplyAsync(quizzes::categoryStats, executor);
        var top = CompletableFuture.supplyAsync(() -> leaderboard.top(5), executor);
        var activity = CompletableFuture.supplyAsync(() -> leaderboard.recentActivity(6), executor);
        var stats = CompletableFuture.supplyAsync(() -> leaderboard.statsFor(userId), executor);
        List<RoomSummary> live = rooms.activeRooms(); // in-memory, no need for another thread

        CompletableFuture.allOf(featured, categories, top, activity, stats).join();
        return new Dashboard(featured.join(), live.stream().limit(5).toList(), categories.join(),
                top.join(), activity.join(), stats.join());
    }
}
