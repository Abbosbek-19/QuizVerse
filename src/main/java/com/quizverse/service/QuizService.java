package com.quizverse.service;

import com.quizverse.domain.*;
import com.quizverse.dto.CategoryStat;
import com.quizverse.dto.QuestionForm;
import com.quizverse.dto.QuizForm;
import com.quizverse.dto.QuizSummary;
import com.quizverse.event.GameEvent;
import com.quizverse.event.GameEventPublisher;
import com.quizverse.event.GameEventType;
import com.quizverse.repository.GameSessionRepository;
import com.quizverse.repository.QuestionRepository;
import com.quizverse.repository.QuizRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Quiz management with ownership checks: only the author (or an admin) may edit or delete a quiz. */
@Service
public class QuizService {

    public record QuestionDetail(String text, List<String> options, int correctIndex) {
    }

    public record QuizDetail(QuizSummary summary, List<QuestionDetail> questions, boolean canEdit) {
    }

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final GameSessionRepository sessions;
    private final UserService users;
    private final GameEventPublisher events;

    public QuizService(QuizRepository quizzes, QuestionRepository questions, GameSessionRepository sessions,
                       UserService users, GameEventPublisher events) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.sessions = sessions;
        this.users = users;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public Page<QuizSummary> browse(Category category, Difficulty difficulty, String search, int page) {
        String term = search == null ? "" : search.trim();
        return quizzes.searchPublic(category, difficulty, term, PageRequest.of(Math.max(page, 0), 12));
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> featured(int limit) {
        return quizzes.findFeatured(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> byAuthor(Long authorId) {
        return quizzes.findByAuthor(authorId);
    }

    @Transactional(readOnly = true)
    public List<QuizSummary> playableQuizzes() {
        return quizzes.searchPublic(null, null, "", PageRequest.of(0, 100)).getContent();
    }

    /** Detail page. Answers are only included for the author/admin – players never see them up front. */
    @Transactional(readOnly = true)
    public QuizDetail detail(Long id, String viewerUsername) {
        User viewer = users.require(viewerUsername);
        Quiz quiz = quizzes.findWithAuthor(id).orElseThrow(() -> new NotFoundException("Quiz not found"));
        boolean canEdit = quiz.isOwnedBy(viewer.getId()) || viewer.isAdmin();
        if (!quiz.isPublic() && !canEdit) throw new AccessDeniedException("This quiz is private");
        QuizSummary summary = quizzes.findSummary(id).orElseThrow();
        List<QuestionDetail> list = List.of();
        if (canEdit) {
            list = quiz.getQuestions().stream().map(q -> new QuestionDetail(q.getText(),
                    q.getOptions().stream().map(AnswerOption::getText).toList(),
                    indexOfCorrect(q))).toList();
        }
        return new QuizDetail(summary, list, canEdit);
    }

    @Transactional(readOnly = true)
    public QuizForm editForm(Long id, String username) {
        Quiz quiz = requireEditable(id, username);
        QuizForm form = new QuizForm();
        form.setTitle(quiz.getTitle());
        form.setDescription(quiz.getDescription());
        form.setCategory(quiz.getCategory());
        form.setDifficulty(quiz.getDifficulty());
        form.setPublicQuiz(quiz.isPublic());
        List<QuestionForm> qs = new ArrayList<>();
        for (Question q : quiz.getQuestions()) {
            QuestionForm qf = new QuestionForm();
            qf.setText(q.getText());
            List<String> opts = new ArrayList<>(q.getOptions().stream().map(AnswerOption::getText).toList());
            while (opts.size() < 4) opts.add("");
            qf.setOptions(opts);
            qf.setCorrectIndex(indexOfCorrect(q));
            qs.add(qf);
        }
        form.setQuestions(qs);
        return form;
    }

    @Transactional
    public Long create(QuizForm form, String username) {
        User author = users.require(username);
        Quiz quiz = new Quiz(form.getTitle().trim(), blankToNull(form.getDescription()),
                form.getCategory(), form.getDifficulty(), author);
        quiz.setPublic(form.isPublicQuiz());
        applyQuestions(quiz, form);
        Long id = quizzes.save(quiz).getId();
        events.publish(GameEvent.global(GameEventType.QUIZ_CREATED, author.getId()));
        return id;
    }

    @Transactional
    public void update(Long id, QuizForm form, String username) {
        Quiz quiz = requireEditable(id, username);
        quiz.setTitle(form.getTitle().trim());
        quiz.setDescription(blankToNull(form.getDescription()));
        quiz.setCategory(form.getCategory());
        quiz.setDifficulty(form.getDifficulty());
        quiz.setPublic(form.isPublicQuiz());
        quiz.clearQuestions();
        quizzes.saveAndFlush(quiz); // delete old questions before inserting the new ones
        applyQuestions(quiz, form);
    }

    @Transactional
    public void delete(Long id, String username) {
        quizzes.delete(requireEditable(id, username));
    }

    @Transactional
    public boolean toggleFeatured(Long id) {
        Quiz quiz = quizzes.findById(id).orElseThrow(() -> new NotFoundException("Quiz not found"));
        quiz.setFeatured(!quiz.isFeatured());
        return quiz.isFeatured();
    }

    @Transactional(readOnly = true)
    public List<CategoryStat> categoryStats() {
        Map<Category, Long> quizCount = toMap(quizzes.countPublicByCategory());
        Map<Category, Long> questionCount = toMap(questions.countPublicByCategory());
        Map<Category, Long> plays = toMap(sessions.countPlaysByCategory());
        List<CategoryStat> stats = new ArrayList<>();
        for (Category c : Category.values()) {
            stats.add(new CategoryStat(c, quizCount.getOrDefault(c, 0L), questionCount.getOrDefault(c, 0L),
                    plays.getOrDefault(c, 0L)));
        }
        stats.sort(Comparator.comparingLong(CategoryStat::plays).reversed());
        return stats;
    }

    // ------------------------------------------------------------------ helpers

    private Quiz requireEditable(Long id, String username) {
        User user = users.require(username);
        Quiz quiz = quizzes.findWithAuthor(id).orElseThrow(() -> new NotFoundException("Quiz not found"));
        if (!quiz.isOwnedBy(user.getId()) && !user.isAdmin()) {
            throw new AccessDeniedException("You can only modify your own quizzes");
        }
        return quiz;
    }

    private static void applyQuestions(Quiz quiz, QuizForm form) {
        for (QuestionForm qf : form.getQuestions()) {
            Question question = new Question(qf.getText().trim());
            for (int i = 0; i < 4; i++) {
                question.addOption(new AnswerOption(qf.getOptions().get(i).trim(), i == qf.getCorrectIndex()));
            }
            quiz.addQuestion(question);
        }
    }

    private static int indexOfCorrect(Question q) {
        for (int i = 0; i < q.getOptions().size(); i++) {
            if (q.getOptions().get(i).isCorrect()) return i;
        }
        return 0;
    }

    private static Map<Category, Long> toMap(List<Object[]> rows) {
        Map<Category, Long> map = new EnumMap<>(Category.class);
        for (Object[] row : rows) {
            if (row[0] != null) map.put((Category) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
