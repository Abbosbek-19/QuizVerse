package com.quizverse.web.api;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.dto.CategoryStat;
import com.quizverse.dto.QuizSummary;
import com.quizverse.service.QuizService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class QuizApiController {

    private final QuizService quizzes;

    public QuizApiController(QuizService quizzes) {
        this.quizzes = quizzes;
    }

    @GetMapping("/quizzes")
    public List<QuizSummary> quizzes(@RequestParam(required = false) Category category,
                                     @RequestParam(required = false) Difficulty difficulty,
                                     @RequestParam(defaultValue = "") String q,
                                     @RequestParam(defaultValue = "0") int page) {
        return quizzes.browse(category, difficulty, q, page).getContent();
    }

    @GetMapping("/categories")
    public List<CategoryStat> categories() {
        return quizzes.categoryStats();
    }
}
