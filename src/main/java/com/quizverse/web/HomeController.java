package com.quizverse.web;

import com.quizverse.service.DashboardService;
import com.quizverse.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final DashboardService dashboard;
    private final UserService users;

    public HomeController(DashboardService dashboard, UserService users) {
        this.dashboard = dashboard;
        this.users = users;
    }

    @GetMapping("/")
    public String landing(Authentication auth) {
        if (auth != null && auth.isAuthenticated()) return "redirect:/dashboard";
        return "index";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails principal, Model model) {
        var user = users.require(principal.getUsername());
        model.addAttribute("dash", dashboard.load(user.getId()));
        return "dashboard";
    }
}
