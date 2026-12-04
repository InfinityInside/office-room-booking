package io.github.infinityinside.roombooking.persistence;

import java.util.Locale;

/** Patterns for SQL LIKE that match the user's text literally. */
public final class LikePatterns {

    /** The escape character to pass to LIKE along with a pattern from this class. */
    public static final char ESCAPE = '\\';

    private LikePatterns() {
    }

    /** "50%" → "%50\%%": lowercase, wildcards escaped, matching anywhere in the value. */
    public static String contains(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}