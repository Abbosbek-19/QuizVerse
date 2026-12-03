package com.quizverse.service;

import com.quizverse.domain.*;
import com.quizverse.dto.QuestionForm;
import com.quizverse.dto.QuizForm;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.repository.GameSessionRepository;
import com.quizverse.repository.QuestionRepository;
import com.quizverse.repository.QuizRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock QuizRepository quizzes;
    @Mock QuestionRepository questions;
    @Mock GameSessionRepository sessions;
    @Mock UserService users;
    @Mock GameEventPublisher events;
    @InjectMocks QuizService service;

    private User author;
    private User stranger;
    private User admin;
    private Quiz quiz;

    @BeforeEach
    void setUp() {
        author = user(1L, "author", Role.USER);
        stranger = user(2L, "stranger", Role.USER);
        admin = user(3L, "admin", Role.ADMIN);
        quiz = new Quiz("Old", null, Category.SCIENCE, Difficulty.EASY, author);
        lenient().when(quizzes.findWithAuthor(10L)).thenReturn(Optional.of(quiz));
    }

    private static User user(long id, String name, Role role) {
        User u = new User(name, name + "@x.io", "h", name);
        ReflectionTestUtils.setField(u, "id", id);
        u.setRole(role);
        return u;
    }

    private static QuizForm form() {
        QuizForm f = new QuizForm();
        f.setTitle("  New title ");
        f.setCategory(Category.HISTORY);
        f.setDifficulty(Difficulty.HARD);
        QuestionForm q = new QuestionForm();
        q.setText("Q?");
        q.setOptions(List.of("a", "b", "c", "d"));
        q.setCorrectIndex(2);
        f.setQuestions(List.of(q));
        return f;
    }

    @Test
    void strangersCannotEditOrDelete() {
        when(users.require("stranger")).thenReturn(stranger);
        assertThatThrownBy(() -> service.update(10L, form(), "stranger")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.delete(10L, "stranger")).isInstanceOf(AccessDeniedException.class);
        verify(quizzes, never()).delete(any());
    }

    @Test
    void authorCanUpdateAndQuestionsAreRebuilt() {
        when(users.require("author")).thenReturn(author);
        service.update(10L, form(), "author");
        assertThat(quiz.getTitle()).isEqualTo("New title");
        assertThat(quiz.getQuestions()).hasSize(1);
        assertThat(quiz.getQuestions().get(0).getCorrectOption().getText()).isEqualTo("c");
    }

    @Test
    void adminCanDeleteAnyQuiz() {
        when(users.require("admin")).thenReturn(admin);
        service.delete(10L, "admin");
        verify(quizzes).delete(quiz);
    }

    @Test
    void creatingAQuizNotifiesObservers() {
        when(users.require("author")).thenReturn(author);
        when(quizzes.save(any())).thenAnswer(inv -> {
            Quiz q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", 55L);
            return q;
        });
        assertThat(service.create(form(), "author")).isEqualTo(55L);
        verify(events).publish(any());
    }
}
