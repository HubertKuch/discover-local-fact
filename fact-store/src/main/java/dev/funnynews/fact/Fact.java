package dev.funnynews.fact;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * A fact ready to be shown.
 *
 * @param externalId identifier within the module, stable between imports
 * @param text translations by language code, {@code en} is required
 * @param attribution source credit shown to the user
 * @param area where the fact makes sense, {@code null} means everywhere
 * @param score how interesting the fact is, 0 to 100
 */
public record Fact(
        String externalId,
        Map<String, String> text,
        String attribution,
        Area area,
        Instant validFrom,
        Instant validTo,
        int score) {

    public Fact {
        requireText(externalId, "externalId");
        requireText(attribution, "attribution");
        text = Map.copyOf(text);
        text.forEach((language, translation) -> requireText(translation, "text." + language));
        if (!text.containsKey("en")) {
            throw new IllegalArgumentException("Fact " + externalId + " has no 'en' text");
        }
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        if (!validFrom.isBefore(validTo)) {
            throw new IllegalArgumentException("Fact " + externalId + " must end after it starts");
        }
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("Fact " + externalId + " has a score outside 0-100");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}
