package com.lab.search;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.Locale;

final class LikePatterns {
    private static final char ESCAPE = '\\';

    private LikePatterns() {}

    static Predicate containsIgnoringCase(CriteriaBuilder cb, Expression<String> field, String text) {
        return cb.like(cb.lower(field), containsPattern(text), ESCAPE);
    }

    /** "50%_" becomes "%50\%\_%", so the user's % and _ match literally instead of acting as wildcards. */
    static String containsPattern(String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
