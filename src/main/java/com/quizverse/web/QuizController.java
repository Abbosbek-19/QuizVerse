package com.quizverse.web;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.dto.QuestionForm;
import com.quizverse.dto.QuizForm;
import com.quizverse.service.QuizService;
import com.quizverse.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/quizzes")
public class QuizController {

    private final QuizService quizzes;
    private final UserService users;

    public QuizController(QuizService quizzes, UserService users) {
        this.quizzes = quizzes;
        this.users = users;
    }

    @GetMapping
    public String browse(@RequestParam(required = false) Category category,
                         @RequestParam(required = false) Difficulty difficulty,
                         @RequestParam(required = false, defaultValue = "") String q,
                         @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", quizzes.browse(category, difficulty, q, page));
        model.addAttribute("category", category);
        model.addAttribute("difficulty", difficulty);
        model.addAttribute("q", q);
        return "quizzes/browse";
    }

    @GetMapping("/mine")
    public String mine(@AuthenticationPrincipal UserDetails principal, Model model) {
        var user = users.require(principal.getUsername());
        model.addAttribute("quizzes", quizzes.byAuthor(user.getId()));
        return "quizzes/mine";
    }

    @GetMapping("/new")
    public String newQuiz(Model model) {
        model.addAttribute("form", QuizForm.blank());
        model.addAttribute("quizId", null);
        return "quizzes/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") QuizForm form, BindingResult binding,
                         @AuthenticationPrincipal UserDetails principal, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            ensureOneQuestion(form);
            model.addAttribute("quizId", null);
            return "quizzes/form";
        }
        Long id = quizzes.create(form, principal.getUsername());
        redirect.addFlashAttribute("success", "Quiz created! It's ready to play.");
        return "redirect:/quizzes/" + id;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("detail", quizzes.detail(id, principal.getUsername()));
        return "quizzes/detail";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("form", quizzes.editForm(id, principal.getUsername()));
        model.addAttribute("quizId", id);
        return "quizzes/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") QuizForm form, BindingResult binding,
                         @AuthenticationPrincipal UserDetails principal, Model model, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            ensureOneQuestion(form);
            model.addAttribute("quizId", id);
            return "quizzes/form";
        }
        quizzes.update(id, form, principal.getUsername());
        redirect.addFlashAttribute("success", "Quiz saved.");
        return "redirect:/quizzes/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal,
                         RedirectAttributes redirect) {
        quizzes.delete(id, principal.getUsername());
        redirect.addFlashAttribute("success", "Quiz deleted.");
        return "redirect:/quizzes/mine";
    }

    @PostMapping("/{id}/feature")
    @PreAuthorize("hasRole('ADMIN')")
    public String toggleFeatured(@PathVariable Long id, RedirectAttributes redirect) {
        boolean featured = quizzes.toggleFeatured(id);
        redirect.addFlashAttribute("success", featured ? "Quiz is now featured." : "Quiz removed from featured.");
        return "redirect:/quizzes/" + id;
    }

    private static void ensureOneQuestion(QuizForm form) {
        if (form.getQuestions().isEmpty()) form.getQuestions().add(new QuestionForm());
    }
}
