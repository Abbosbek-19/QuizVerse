package com.quizverse.game;

import com.quizverse.dto.Initials;

public record PlayerView(String username, String displayName, String avatarColor, String initials,
                         boolean connected, boolean host, int score, int correct, int streak, boolean answered) {

    static PlayerView of(LivePlayer p, String hostUsername, int questionIndex) {
        return new PlayerView(p.getUsername(), p.getDisplayName(), p.getAvatarColor(),
                Initials.of(p.getDisplayName(), p.getUsername()), p.isConnected(),
                p.getUsername().equals(hostUsername), p.getScore(), p.getCorrect(), p.getStreak(),
                questionIndex >= 0 && p.hasAnswered(questionIndex));
    }
}
