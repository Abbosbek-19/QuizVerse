package com.quizverse.web;

import com.quizverse.dto.ProfileForm;
import com.quizverse.service.AchievementService;
import com.quizverse.service.LeaderboardService;
import com.quizverse.service.QuizService;
import com.quizverse.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final UserService users;
    private final LeaderboardService leaderboard;
    private final AchievementService achievements;
    private final QuizService quizzes;

    public ProfileController(UserService users, LeaderboardService leaderboard, AchievementService achievements,
                             QuizService quizzes) {
        this.users = users;
        this.leaderboard = leaderboard;
        this.achievements = achievements;
        this.quizzes = quizzes;
    }

    @GetMapping("/profile")
    public String myProfile(@AuthenticationPrincipal UserDetails principal) {
        return "redirect:/u/" + principal.getUsername();
    }

    @GetMapping("/u/{username}")
    public String profile(@PathVariable String username, @AuthenticationPrincipal UserDetails principal,
                          Model model) {
        var user = users.require(username);
        model.addAttribute("profile", user);
        model.addAttribute("own", user.getUsername().equals(principal.getUsername()));
        model.addAttribute("stats", leaderboard.statsFor(user.getId()));
        model.addAttribute("achievements", achievements.allFor(user.getId()));
        model.addAttribute("history", leaderboard.historyFor(user.getId(), 10));
        model.addAttribute("quizzes", quizzes.byAuthor(user.getId()).stream()
                .filter(q -> q.publicQuiz() || user.getUsername().equals(principal.getUsername())).toList());
        return "profile/view";
    }

    @GetMapping("/profile/edit")
    public String editForm(@AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("form", users.profileForm(users.require(principal.getUsername())));
        model.addAttribute("colors", UserService.AVATAR_COLORS);
        return "profile/edit";
    }

    @PostMapping("/profile/edit")
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult binding,
                         @AuthenticationPrincipal UserDetails principal, Model model, RedirectAttributes redirect) {
        model.addAttribute("colors", UserService.AVATAR_COLORS);
        if (binding.hasErrors()) return "profile/edit";
        try {
            users.updateProfile(principal.getUsername(), form);
        } catch (UserService.RegistrationException ex) {
            binding.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return "profile/edit";
        }
        redirect.addFlashAttribute("success", "Profile updated.");
        return "redirect:/profile";
    }
}
