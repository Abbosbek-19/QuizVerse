package com.quizverse.dto;

public final class Initials {
    private Initials() {
    }

    public static String of(String displayName, String username) {
        String source = displayName != null && !displayName.isBlank() ? displayName : username;
        if (source == null || source.isBlank()) return "?";
        String[] parts = source.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        return source.substring(0, Math.min(2, source.length())).toUpperCase();
    }
}
