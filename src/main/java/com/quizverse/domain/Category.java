package com.quizverse.domain;

/** Quiz categories, each with a display name, a Bootstrap icon and an accent colour for the UI. */
public enum Category {
    SCIENCE("Science", "bi-radioactive", "#22d3ee"),
    HISTORY("History", "bi-hourglass-split", "#f59e0b"),
    GEOGRAPHY("Geography", "bi-globe-americas", "#34d399"),
    TECHNOLOGY("Technology", "bi-cpu", "#a78bfa"),
    SPORTS("Sports", "bi-trophy", "#fb7185"),
    ENTERTAINMENT("Movies & Music", "bi-film", "#f472b6");

    private final String displayName;
    private final String icon;
    private final String color;

    Category(String displayName, String icon, String color) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
    }

    public String getDisplayName() { return displayName; }
    public String getIcon() { return icon; }
    public String getColor() { return color; }
}
