package com.team4.api.leaderboard;

import com.team4.api.common.ApiException;

import java.time.Duration;

/**
 * Fereastra de timp pentru filtrarea leaderboard-ului. Ferestrele
 * DAILY/WEEKLY/MONTHLY sunt glisante (de la momentul cererii), nu calendaristice.
 */
public enum LeaderboardPeriod {

    ALL_TIME("all-time", null),
    DAILY("daily", Duration.ofDays(1)),
    WEEKLY("weekly", Duration.ofDays(7)),
    MONTHLY("monthly", Duration.ofDays(30));

    private final String value;
    private final Duration window;

    LeaderboardPeriod(String value, Duration window) {
        this.value = value;
        this.window = window;
    }

    public String value() {
        return value;
    }

    public Duration window() {
        return window;
    }

    public static LeaderboardPeriod fromQueryParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return ALL_TIME;
        }
        for (LeaderboardPeriod period : values()) {
            if (period.value.equalsIgnoreCase(raw)) {
                return period;
            }
        }
        throw ApiException.badRequest("INVALID_PERIOD",
                "period must be one of: daily, weekly, monthly, all-time.");
    }
}
