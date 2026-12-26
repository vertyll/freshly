package com.vertyll.freshly.web.error;

import java.util.Locale;
import java.util.regex.Pattern;

/** The names of rejected fields as the client sent them, where validation reports those of the code. */
final class FieldNames {
    private static final Pattern WORD_START = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])");

    private FieldNames() {
    }

    static String onTheWire(String name) {
        return WORD_START.matcher(name).replaceAll("_").toLowerCase(Locale.ROOT);
    }
}
