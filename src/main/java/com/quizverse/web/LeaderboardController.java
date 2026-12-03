package com.quizverse.web;

import com.quizverse.service.LeaderboardService;
import com.quizverse.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LeaderboardController {

    private final LeaderboardService leaderboard;
    private final UserService users;

    public LeaderboardController(LeaderboardService leaderboard, UserService users) {
        this.leaderboard = leaderboard;
        this.users = users;
    }

    @GetMapping("/leaderboard")
    public String leaderboard(@AuthenticationPrincipal UserDetails principal, Model model) {
        var user = users.require(principal.getUsername());
        model.addAttribute("entries", leaderboard.top(50));
        model.addAttribute("myStats", leaderboard.statsFor(user.getId()));
        return "leaderboard";
    }
}
