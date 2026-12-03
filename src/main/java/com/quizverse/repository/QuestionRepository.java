package com.quizverse.repository;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("select q.id from Question q where q.quiz.isPublic = true "
            + "and (:category is null or q.quiz.category = :category) and q.quiz.difficulty = :difficulty")
    List<Long> findIdsMatching(@Param("category") Category category, @Param("difficulty") Difficulty difficulty);

    @Query("select q.id from Question q where q.quiz.isPublic = true "
            + "and (:category is null or q.quiz.category = :category) and q.quiz.difficulty <> :difficulty")
    List<Long> findIdsOtherDifficulty(@Param("category") Category category, @Param("difficulty") Difficulty difficulty);

    @Query("select q.id from Question q where q.quiz.id = :quizId order by q.position")
    List<Long> findIdsByQuiz(@Param("quizId") Long quizId);

    @Query("select distinct q from Question q left join fetch q.options where q.id in :ids")
    List<Question> findAllWithOptions(@Param("ids") Collection<Long> ids);

    @Query("select q.quiz.category, count(q) from Question q where q.quiz.isPublic = true group by q.quiz.category")
    List<Object[]> countPublicByCategory();
}
