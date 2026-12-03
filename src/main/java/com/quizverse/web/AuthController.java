package com.quizverse.web;

import com.quizverse.dto.RegisterForm;
import com.quizverse.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        if (auth != null && auth.isAuthenticated()) return "redirect:/dashboard";
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication auth, Model model) {
        if (auth != null && auth.isAuthenticated()) return "redirect:/dashboard";
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding,
                           RedirectAttributes redirect) {
        if (binding.hasErrors()) return "auth/register";
        try {
            users.register(form);
        } catch (UserService.RegistrationException ex) {
            binding.rejectValue(ex.getField(), "invalid", ex.getMessage());
            return "auth/register";
        }
        redirect.addFlashAttribute("registered", form.getUsername());
        return "redirect:/login";
    }
}
