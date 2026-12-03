package com.quizverse.dto;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** Form backing object for creating / editing a quiz with its questions. */
public class QuizForm {

    @NotBlank(message = "Title is required")
    @Size(max = 120, message = "Title is too long")
    private String title;

    @Size(max = 500, message = "Description is too long")
    private String description;

    @NotNull(message = "Choose a category")
    private Category category;

    @NotNull(message = "Choose a difficulty")
    private Difficulty difficulty;

    private boolean publicQuiz = true;

    @Valid
    @Size(min = 1, max = 50, message = "A quiz needs between 1 and 50 questions")
    private List<QuestionForm> questions = new ArrayList<>();

    public static QuizForm blank() {
        QuizForm form = new QuizForm();
        form.getQuestions().add(new QuestionForm());
        return form;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public boolean isPublicQuiz() { return publicQuiz; }
    public void setPublicQuiz(boolean publicQuiz) { this.publicQuiz = publicQuiz; }
    public List<QuestionForm> getQuestions() { return questions; }
    public void setQuestions(List<QuestionForm> questions) { this.questions = questions; }
}
