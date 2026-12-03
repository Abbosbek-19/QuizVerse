package com.quizverse.service;

import com.quizverse.domain.AnswerOption;
import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.Question;
import com.quizverse.game.LiveQuestion;
import com.quizverse.game.OptionView;
import com.quizverse.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Picks questions for a game and converts them into immutable {@link LiveQuestion} snapshots. */
@Service
public class QuestionSelectionService {

    private final QuestionRepository questions;

    public QuestionSelectionService(QuestionRepository questions) {
        this.questions = questions;
    }

    /**
     * Random questions from public quizzes of the category ({@code null} = all categories).
     * Questions of the requested difficulty come first; other difficulties of the same category
     * fill the gap when there are not enough.
     */
    @Transactional(readOnly = true)
    public List<LiveQuestion> forCategory(Category category, Difficulty difficulty, int count) {
        List<Long> ids = shuffled(questions.findIdsMatching(category, difficulty));
        if (ids.size() < count) {
            ids.addAll(shuffled(questions.findIdsOtherDifficulty(category, difficulty)));
        }
        List<Long> chosen = ids.subList(0, Math.min(count, ids.size()));
        if (chosen.isEmpty()) {
            throw new GameException("There are no questions for this category yet");
        }
        return load(chosen);
    }

    /** All questions of one quiz in their authored order (optionally limited). */
    @Transactional(readOnly = true)
    public List<LiveQuestion> forQuiz(Long quizId, int limit) {
        List<Long> ids = questions.findIdsByQuiz(quizId);
        if (ids.isEmpty()) throw new GameException("This quiz has no questions");
        if (limit > 0 && ids.size() > limit) ids = ids.subList(0, limit);
        return load(ids);
    }

    private List<LiveQuestion> load(List<Long> ids) {
        Map<Long, Question> byId = questions.findAllWithOptions(ids).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        List<LiveQuestion> result = new ArrayList<>(ids.size());
        for (Long id : ids) {
            Question q = byId.get(id);
            if (q == null || q.getOptions().size() < 2 || q.getCorrectOption() == null) continue;
            List<OptionView> options = new ArrayList<>();
            for (AnswerOption o : q.getOptions()) {
                options.add(new OptionView(o.getId(), o.getText()));
            }
            Collections.shuffle(options, ThreadLocalRandom.current());
            result.add(new LiveQuestion(q.getId(), q.getText(), options, q.getCorrectOption().getId()));
        }
        if (result.isEmpty()) throw new GameException("No playable questions found");
        return result;
    }

    private static List<Long> shuffled(List<Long> source) {
        List<Long> copy = new ArrayList<>(source);
        Collections.shuffle(copy, ThreadLocalRandom.current());
        return copy;
    }
}
