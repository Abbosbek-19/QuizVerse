package com.quizverse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * QuizVerse entry point.
 * <p>
 * Architecture (MVC): web controllers -> services -> repositories -> JPA entities,
 * with Thymeleaf views and a STOMP/WebSocket channel for real-time multiplayer.
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class QuizVerseApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuizVerseApplication.class, args);
    }
}
