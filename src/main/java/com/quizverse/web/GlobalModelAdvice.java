package com.quizverse.web;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.dto.AchievementView;
import com.quizverse.dto.CurrentUser;
import com.quizverse.service.AchievementService;
import com.quizverse.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/** Adds data that every page needs (logged-in user, notifications, active menu item). */
@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAdvice {

    private final UserService users;
    private final AchievementService achievements;

    public GlobalModelAdvice(UserService users, AchievementService achievements) {
        this.users = users;
        this.achievements = achievements;
    }

    @ModelAttribute
    public void addCommonAttributes(Model model, HttpServletRequest request) {
        model.addAttribute("currentPath", request.getRequestURI());
        model.addAttribute("allCategories", Category.values());
        model.addAttribute("allDifficulties", Difficulty.values());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return;
        users.find(auth.getName()).ifPresent(user -> {
            model.addAttribute("currentUser", CurrentUser.of(user));
            List<AchievementView> recent = achievements.recentFor(user.getId(), 5);
            model.addAttribute("notifications", recent);
        });
    }
}
