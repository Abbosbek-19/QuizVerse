package com.quizverse.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tunables from application.properties ({@code quizverse.game.*}). */
@ConfigurationProperties(prefix = "quizverse.game")
public record GameSettings(int workerThreads, int schedulerThreads, int countdownSeconds, int reviewSeconds,
                           int roomIdleMinutes, int soloIdleMinutes) {

    public GameSettings {
        if (workerThreads <= 0) workerThreads = 8;
        if (schedulerThreads <= 0) schedulerThreads = 4;
        if (countdownSeconds <= 0) countdownSeconds = 3;
        if (reviewSeconds <= 0) reviewSeconds = 4;
        if (roomIdleMinutes <= 0) roomIdleMinutes = 20;
        if (soloIdleMinutes <= 0) soloIdleMinutes = 30;
    }
}
