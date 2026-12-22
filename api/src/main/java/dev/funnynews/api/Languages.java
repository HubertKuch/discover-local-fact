package dev.funnynews.api;

import java.util.List;
import java.util.Locale;

/** Languages the API can answer in, see ADR 0007. */
final class Languages {

    private static final Locale DEFAULT = Locale.ENGLISH;
    private static final List<Locale> SUPPORTED = List.of(DEFAULT, Locale.of("pl"));

    private Languages() {}

    /** Picks the best supported language, English when nothing matches or the header is malformed. */
    static String choose(String acceptLanguage) {
        if (acceptLanguage == null) {
            return DEFAULT.getLanguage();
        }
        try {
            var match = Locale.lookup(Locale.LanguageRange.parse(acceptLanguage), SUPPORTED);
            return (match == null ? DEFAULT : match).getLanguage();
        } catch (IllegalArgumentException e) {
            return DEFAULT.getLanguage();
        }
    }
}
