package com.quizverse.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread pools used by QuizVerse. Both are Spring singletons, shared by the whole application,
 * and shut down cleanly with the context.
 * <ul>
 *   <li>{@code gameTaskExecutor} – background work: saving results, achievement evaluation,
 *       loading dashboard widgets in parallel.</li>
 *   <li>{@code gameScheduler} – timed game events: lobby countdown, per-question timers,
 *       review pauses and reconnect grace periods.</li>
 * </ul>
 */
@Configuration
public class ConcurrencyConfig {

    private static final Logger log = LoggerFactory.getLogger(ConcurrencyConfig.class);

    @Bean(name = "gameTaskExecutor", destroyMethod = "shutdown")
    public ExecutorService gameTaskExecutor(GameSettings settings) {
        return Executors.newFixedThreadPool(settings.workerThreads(), namedThreads("qv-worker-"));
    }

    @Bean(name = "gameScheduler", destroyMethod = "shutdownNow")
    public ScheduledExecutorService gameScheduler(GameSettings settings) {
        return Executors.newScheduledThreadPool(settings.schedulerThreads(), namedThreads("qv-timer-"));
    }

    private static ThreadFactory namedThreads(String prefix) {
        AtomicInteger counter = new AtomicInteger(1);
        return runnable -> {
            Thread t = new Thread(runnable, prefix + counter.getAndIncrement());
            t.setDaemon(true);
            t.setUncaughtExceptionHandler((thread, ex) -> log.error("Uncaught error in {}", thread.getName(), ex));
            return t;
        };
    }
}
