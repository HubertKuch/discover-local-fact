package dev.funnynews.fact;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FactTest {

    private static final Instant NOW = Instant.parse("2026-12-22T12:00:00Z");

    @Test
    void rejectsFactWithoutEnglishText() {
        assertThrows(IllegalArgumentException.class, () -> fact(Map.of("pl", "Tekst"), NOW.plusSeconds(1), 50));
    }

    @Test
    void rejectsFactThatNeverEndsOrEndsBeforeItStarts() {
        assertThrows(NullPointerException.class, () -> fact(Map.of("en", "Text"), null, 50));
        assertThrows(IllegalArgumentException.class, () -> fact(Map.of("en", "Text"), NOW, 50));
    }

    @Test
    void rejectsScoreOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> fact(Map.of("en", "Text"), NOW.plusSeconds(1), 101));
    }

    @ParameterizedTest
    @CsvSource({"91,0,1", "0,181,1", "NaN,0,1", "0,0,0", "0,0,NaN", "0,0,1000001"})
    void rejectsInvalidArea(double latitude, double longitude, double radius) {
        assertThrows(IllegalArgumentException.class, () -> new Area(latitude, longitude, radius));
    }

    private static Fact fact(Map<String, String> text, Instant validTo, int score) {
        return new Fact("id", text, "Source", null, NOW, validTo, score);
    }
}
