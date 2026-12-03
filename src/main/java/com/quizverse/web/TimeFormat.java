package com.quizverse.web;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting helpers available in templates as {@code @fmt}. */
@Component("fmt")
public class TimeFormat {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    public String ago(Instant instant) {
        if (instant == null) return "";
        long seconds = Duration.between(instant, Instant.now()).getSeconds();
        if (seconds < 60) return "just now";
        if (seconds < 3600) return (seconds / 60) + "m ago";
        if (seconds < 86_400) return (seconds / 3600) + "h ago";
        if (seconds < 7 * 86_400) return (seconds / 86_400) + "d ago";
        return DATE.format(instant);
    }

    public String date(Instant instant) {
        return instant == null ? "" : DATE.format(instant);
    }

    public String seconds(long millis) {
        return String.format(Locale.ENGLISH, "%.1fs", millis / 1000.0);
    }

    public String number(long value) {
        return String.format(Locale.ENGLISH, "%,d", value);
    }
}
