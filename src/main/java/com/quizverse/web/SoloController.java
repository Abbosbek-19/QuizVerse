package com.quizverse.web;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.GameMode;
import com.quizverse.dto.SoloStartRequest;
import com.quizverse.repository.GameResultRepository;
import com.quizverse.service.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/solo")
public class SoloController {

    private final SoloGameService soloGames;
    private final QuizService quizzes;
    private final UserService users;
    private final LeaderboardService leaderboard;
    private final GameResultRepository results;

    public SoloController(SoloGameService soloGames, QuizService quizzes, UserService users,
                          LeaderboardService leaderboard, GameResultRepository results) {
        this.soloGames = soloGames;
        this.quizzes = quizzes;
        this.users = users;
        this.leaderboard = leaderboard;
        this.results = results;
    }

    @GetMapping
    public String setup(@RequestParam(required = false) Long quizId,
                        @RequestParam(required = false) Category category,
                        @AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("categoryStats", quizzes.categoryStats());
        model.addAttribute("selectedCategory", category);
        if (quizId != null) {
            model.addAttribute("quiz", quizzes.detail(quizId, principal.getUsername()).summary());
        }
        return "solo/setup";
    }

    @PostMapping("/start")
    public String start(@RequestParam(required = false) String category,
                        @RequestParam(defaultValue = "MEDIUM") Difficulty difficulty,
                        @RequestParam(defaultValue = "10") int questionCount,
                        @RequestParam(required = false) Long quizId,
                        @AuthenticationPrincipal UserDetails principal, RedirectAttributes redirect) {
        Category cat = category == null || category.isBlank() || "MIXED".equals(category)
                ? null : Category.valueOf(category);
        try {
            var game = soloGames.start(principal.getUsername(),
                    new SoloStartRequest(cat, difficulty, questionCount, quizId));
            return "redirect:/solo/play/" + game.getId();
        } catch (GameException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/solo";
        }
    }

    @GetMapping("/play/{gameId}")
    public String play(@PathVariable String gameId, @AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("game", soloGames.get(gameId, principal.getUsername()));
        return "solo/play";
    }

    @GetMapping("/result/{sessionId}")
    @Transactional(readOnly = true)
    public String result(@PathVariable Long sessionId, @AuthenticationPrincipal UserDetails principal, Model model) {
        var user = users.require(principal.getUsername());
        var result = results.findForSessionAndUser(sessionId, user.getId())
                .orElseThrow(() -> new NotFoundException("Result not found"));
        var session = result.getSession();
        model.addAttribute("result", result);
        model.addAttribute("gameSession", session);
        model.addAttribute("quizTitle", session.getQuiz() == null ? null : session.getQuiz().getTitle());
        model.addAttribute("quizId", session.getQuiz() == null ? null : session.getQuiz().getId());
        model.addAttribute("stats", leaderboard.statsFor(user.getId()));
        if (session.getMode() == GameMode.MULTIPLAYER) {
            model.addAttribute("standings", results.findBySession(sessionId));
        }
        return "solo/result";
    }
}
