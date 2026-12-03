package com.quizverse.service;

import com.quizverse.domain.Achievement;
import com.quizverse.domain.GameMode;
import com.quizverse.domain.User;
import com.quizverse.domain.UserAchievement;
import com.quizverse.dto.AchievementView;
import com.quizverse.dto.UserStats;
import com.quizverse.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementServiceTest {

    @Mock AchievementRepository achievements;
    @Mock UserAchievementRepository userAchievements;
    @Mock GameResultRepository results;
    @Mock QuizRepository quizzes;
    @Mock UserRepository users;
    @Mock LeaderboardService leaderboard;
    @InjectMocks AchievementService service;

    @Test
    void awardsNewlyEarnedAchievementsOnly() {
        when(achievements.findAllByOrderByIdAsc()).thenReturn(List.of(
                new Achievement("FIRST_GAME", "First Steps", "d", "bi-flag"),
                new Achievement("FIRST_WIN", "Champion", "d", "bi-trophy"),
                new Achievement("POINTS_25K", "High Roller", "d", "bi-gem")));
        when(userAchievements.findCodesForUser(1L)).thenReturn(Set.of("FIRST_GAME"));
        when(leaderboard.statsFor(1L)).thenReturn(new UserStats(3, 4_000, 2_000, 1, 20, 30, 4000, 2));
        when(users.getReferenceById(1L)).thenReturn(new User("alice", "a@x.io", "h", "Alice"));
        when(userAchievements.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<AchievementView> unlocked = service.evaluate(1L);

        assertThat(unlocked).extracting(AchievementView::code).containsExactly("FIRST_WIN");
        verify(userAchievements, times(1)).save(any(UserAchievement.class));
    }

    @Test
    void skipsStatisticsQueriesWhenEverythingIsAlreadyOwned() {
        when(achievements.findAllByOrderByIdAsc()).thenReturn(List.of(new Achievement("FIRST_GAME", "n", "d", "i")));
        when(userAchievements.findCodesForUser(1L)).thenReturn(Set.of("FIRST_GAME"));

        assertThat(service.evaluate(1L)).isEmpty();
        verifyNoInteractions(leaderboard, results);
    }

    @Test
    void rulesMatchTheirThresholds() {
        var p = new AchievementService.Progress(10, 25_000, 5, 5, 1, 1, 1, 1);
        assertThat(AchievementService.RULES).allSatisfy((code, rule) -> assertThat(rule.test(p)).as(code).isTrue());
        var none = new AchievementService.Progress(0, 0, 0, 0, 0, 0, 0, 0);
        assertThat(AchievementService.RULES).allSatisfy((code, rule) -> assertThat(rule.test(none)).as(code).isFalse());
    }
}
