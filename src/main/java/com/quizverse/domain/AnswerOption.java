package com.quizverse.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "answer_options")
public class AnswerOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false, length = 200)
    private String text;

    @Column(nullable = false)
    private boolean correct;

    @Column(nullable = false)
    private int position;

    protected AnswerOption() {
    }

    public AnswerOption(String text, boolean correct) {
        this.text = text;
        this.correct = correct;
    }

    public Long getId() { return id; }
    public Question getQuestion() { return question; }
    void setQuestion(Question question) { this.question = question; }
    public String getText() { return text; }
    public boolean isCorrect() { return correct; }
    public int getPosition() { return position; }
    void setPosition(int position) { this.position = position; }
}
