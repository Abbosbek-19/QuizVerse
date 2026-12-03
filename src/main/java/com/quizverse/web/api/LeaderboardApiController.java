package com.quizverse.web.api;

import com.quizverse.dto.AchievementView;
import com.quizverse.dto.LeaderboardEntry;
import com.quizverse.dto.UserStats;
import com.quizverse.service.AchievementService;
import com.quizverse.service.LeaderboardService;
import com.quizverse.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LeaderboardApiController {

    private final LeaderboardService leaderboard;
    private final AchievementService achievements;
    private final UserService users;

    public LeaderboardApiController(LeaderboardService leaderboard, AchievementService achievements,
                                    UserService users) {
        this.leaderboard = leaderboard;
        this.achievements = achievements;
        this.users = users;
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(@RequestParam(defaultValue = "20") int limit) {
        return leaderboard.top(Math.max(1, Math.min(limit, 100)));
    }

    @GetMapping("/me/stats")
    public UserStats myStats(@AuthenticationPrincipal UserDetails principal) {
        return leaderboard.statsFor(users.require(principal.getUsername()).getId());
    }

    @GetMapping("/me/achievements")
    public List<AchievementView> myAchievements(@AuthenticationPrincipal UserDetails principal) {
        return achievements.allFor(users.require(principal.getUsername()).getId());
    }
}
