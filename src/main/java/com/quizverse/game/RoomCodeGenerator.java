package com.quizverse.game;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.function.Predicate;

/** Generates short, human friendly room codes (no 0/O or 1/I confusion). */
@Component
public class RoomCodeGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 6;
    private static final int MAX_ATTEMPTS = 50;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /** Returns a code for which {@code isTaken} is false. */
    public String nextUnique(Predicate<String> isTaken) {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            String code = next();
            if (!isTaken.test(code)) return code;
        }
        throw new IllegalStateException("Could not generate a unique room code");
    }
}
