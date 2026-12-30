package com.vertyll.freshly.web.http;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

/**
 * Whether the client asks how many entries a list has in all. Counting them reads the whole list, so it is done for who
 * says {@code Prefer: return=total-count} (RFC 7240).
 */
public final class TotalCount {

    public static final String PREFER = "Prefer";

    public static final String PREFERENCE_APPLIED = "Preference-Applied";
    public static final String PREFERENCE = "return=total-count";

    private TotalCount() {
    }

    public static boolean isAskedForBy(@Nullable String preferences) {
        return preferences != null && Arrays.stream(preferences.split(","))
            .map(TotalCount::withoutParameters)
            .anyMatch(PREFERENCE::equalsIgnoreCase);
    }

    /** A preference may have parameters after a semicolon, and its value may stand in quotes. */
    private static String withoutParameters(String preference) {
        return preference.split(";", 2)[0].replaceAll("[\\s\"]", "");
    }
}
