package com.quizverse.service;

import com.quizverse.dto.ActivityItem;
import com.quizverse.dto.LeaderboardEntry;
import com.quizverse.dto.UserStats;
import com.quizverse.repository.GameResultRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Rankings and player statistics, aggregated directly in the database from game results. */
@Service
@Transactional(readOnly = true)
public class LeaderboardService {

    private final GameResultRepository results;

    public LeaderboardService(GameResultRepository results) {
        this.results = results;
    }

    public List<LeaderboardEntry> top(int limit) {
        List<Object[]> rows = results.leaderboard(PageRequest.of(0, limit));
        List<LeaderboardEntry> entries = new ArrayList<>(rows.size());
        int rank = 0;
        long previousScore = Long.MIN_VALUE;
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            long total = num(r[4]);
            if (total != previousScore) rank = i + 1; // equal totals share a rank
            previousScore = total;
            entries.add(new LeaderboardEntry(rank, (Long) r[0], (String) r[1], (String) r[2], (String) r[3],
                    total, num(r[5]), num(r[6]), (int) num(r[7])));
        }
        return entries;
    }

    public UserStats statsFor(Long userId) {
        List<Object[]> rows = results.statsForUser(userId);
        if (rows.isEmpty()) return UserStats.empty();
        Object[] r = rows.get(0);
        long games = num(r[0]);
        if (games == 0) return UserStats.empty();
        long total = num(r[1]);
        int rank = (int) results.countPlayersAhead(total) + 1;
        return new UserStats(games, total, (int) num(r[2]), num(r[3]), num(r[4]), num(r[5]),
                Math.round(((Number) r[6]).doubleValue()), rank);
    }

    public List<ActivityItem> recentActivity(int limit) {
        return results.recentActivity(PageRequest.of(0, limit));
    }

    public List<ActivityItem> historyFor(Long userId, int limit) {
        return results.recentActivityForUser(userId, PageRequest.of(0, limit));
    }

    private static long num(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
