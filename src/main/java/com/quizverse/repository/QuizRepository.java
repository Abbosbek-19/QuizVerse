package com.quizverse.repository;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.domain.Quiz;
import com.quizverse.dto.QuizSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    String SUMMARY = "select new com.quizverse.dto.QuizSummary(q.id, q.title, q.description, q.category, q.difficulty, "
            + "a.username, a.displayName, (select count(x) from Question x where x.quiz = q), q.featured, q.isPublic, q.createdAt) "
            + "from Quiz q join q.author a ";

    @Query(value = SUMMARY
            + "where q.isPublic = true "
            + "and (:category is null or q.category = :category) "
            + "and (:difficulty is null or q.difficulty = :difficulty) "
            + "and (lower(q.title) like lower(concat('%', :search, '%')) "
            + "     or lower(coalesce(q.description, '')) like lower(concat('%', :search, '%'))) "
            + "order by q.featured desc, q.createdAt desc",
            countQuery = "select count(q) from Quiz q where q.isPublic = true "
                    + "and (:category is null or q.category = :category) "
                    + "and (:difficulty is null or q.difficulty = :difficulty) "
                    + "and (lower(q.title) like lower(concat('%', :search, '%')) "
                    + "     or lower(coalesce(q.description, '')) like lower(concat('%', :search, '%')))")
    Page<QuizSummary> searchPublic(@Param("category") Category category,
                                   @Param("difficulty") Difficulty difficulty,
                                   @Param("search") String search,
                                   Pageable pageable);

    @Query(SUMMARY + "where q.isPublic = true and q.featured = true order by q.createdAt desc")
    List<QuizSummary> findFeatured(Pageable pageable);

    @Query(SUMMARY + "where a.id = :authorId order by q.updatedAt desc")
    List<QuizSummary> findByAuthor(@Param("authorId") Long authorId);

    @Query(SUMMARY + "where q.id = :id")
    Optional<QuizSummary> findSummary(@Param("id") Long id);

    @Query("select q from Quiz q join fetch q.author where q.id = :id")
    Optional<Quiz> findWithAuthor(@Param("id") Long id);

    long countByAuthorId(Long authorId);

    @Query("select q.category, count(q) from Quiz q where q.isPublic = true group by q.category")
    List<Object[]> countPublicByCategory();
}
