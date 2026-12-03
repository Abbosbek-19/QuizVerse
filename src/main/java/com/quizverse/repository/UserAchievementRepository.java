package com.quizverse.repository;

import com.quizverse.domain.UserAchievement;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface UserAchievementRepository extends JpaRepository<UserAchievement, Long> {

    @Query("select ua from UserAchievement ua join fetch ua.achievement where ua.user.id = :userId order by ua.earnedAt desc")
    List<UserAchievement> findForUser(@Param("userId") Long userId);

    @Query("select ua from UserAchievement ua join fetch ua.achievement where ua.user.id = :userId order by ua.earnedAt desc")
    List<UserAchievement> findRecentForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("select ua.achievement.code from UserAchievement ua where ua.user.id = :userId")
    Set<String> findCodesForUser(@Param("userId") Long userId);
}
