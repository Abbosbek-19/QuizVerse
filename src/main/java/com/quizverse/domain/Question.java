package com.quizverse.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(nullable = false)
    private int position;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<AnswerOption> options = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Question() {
    }

    public Question(String text) {
        this.text = text;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public void addOption(AnswerOption option) {
        option.setQuestion(this);
        option.setPosition(options.size());
        options.add(option);
    }

    public AnswerOption getCorrectOption() {
        return options.stream().filter(AnswerOption::isCorrect).findFirst().orElse(null);
    }

    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public int getPosition() { return position; }
    void setPosition(int position) { this.position = position; }
    public List<AnswerOption> getOptions() { return options; }
}
