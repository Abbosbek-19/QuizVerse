package com.quizverse.dto;

import com.quizverse.domain.User;

/** Lightweight view of the logged-in user exposed to every template. */
public record CurrentUser(Long id, String username, String displayName, String avatarColor, boolean admin) {

    public static CurrentUser of(User user) {
        return new CurrentUser(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getAvatarColor(), user.isAdmin());
    }

    public String initials() {
        return Initials.of(displayName, username);
    }

    public String firstName() {
        return displayName.trim().split("\\s+")[0];
    }
}
