package com.quizverse.repository;

import com.quizverse.domain.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    @Query("select s.category, count(s) from GameSession s where s.category is not null group by s.category")
    List<Object[]> countPlaysByCategory();
}
