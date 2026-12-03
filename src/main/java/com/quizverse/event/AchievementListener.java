package com.quizverse.event;

import com.quizverse.dto.AchievementView;
import com.quizverse.repository.UserRepository;
import com.quizverse.service.AchievementService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;

/**
 * Observer that evaluates achievements when a game is finished or a quiz is created.
 * <p>
 * The work runs asynchronously on the shared worker {@link ExecutorService} so that the game loop
 * and HTTP requests never wait for it. Evaluation for one user is serialised with a per-user lock
 * so two games finishing at the same time cannot award the same achievement twice.
 */
@Component
public class AchievementListener implements GameEventListener {

    private static final Logger log = LoggerFactory.getLogger(AchievementListener.class);

    private final GameEventPublisher publisher;
    private final AchievementService achievementService;
    private final UserRepository userRepository;
    private final ExecutorService executor;
    private final ConcurrentMap<Long, Object> userLocks = new ConcurrentHashMap<>();

    public AchievementListener(GameEventPublisher publisher, AchievementService achievementService,
                               UserRepository userRepository,
                               @Qualifier("gameTaskExecutor") ExecutorService executor) {
        this.publisher = publisher;
        this.achievementService = achievementService;
        this.userRepository = userRepository;
        this.executor = executor;
    }

    @PostConstruct
    void register() {
        publisher.subscribe(this);
    }

    @Override
    public boolean supports(GameEventType type) {
        return type == GameEventType.GAME_FINISHED || type == GameEventType.QUIZ_CREATED;
    }

    @Override
    public void onEvent(GameEvent event) {
        List<Long> userIds = switch (event.payload()) {
            case GameFinishedPayload p -> p.userIds();
            case Long userId -> List.of(userId);
            default -> List.of();
        };
        for (Long userId : userIds) {
            executor.submit(() -> evaluate(userId));
        }
    }

    void evaluate(Long userId) {
        try {
            List<AchievementView> unlocked;
            synchronized (userLocks.computeIfAbsent(userId, id -> new Object())) {
                unlocked = achievementService.evaluate(userId);
            }
            if (unlocked.isEmpty()) return;
            String username = userRepository.findById(userId).map(u -> u.getUsername()).orElse(null);
            if (username == null) return;
            for (AchievementView a : unlocked) {
                publisher.publish(GameEvent.global(GameEventType.ACHIEVEMENT_UNLOCKED,
                        new AchievementUnlockedPayload(username, a.code(), a.name(), a.description(), a.icon())));
            }
        } catch (RuntimeException ex) {
            log.error("Achievement evaluation failed for user {}", userId, ex);
        }
    }
}
