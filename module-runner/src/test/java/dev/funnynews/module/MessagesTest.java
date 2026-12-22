package dev.funnynews.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.ZonedDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MessagesTest {

    private final Messages messages = new Messages(MessagesTest.class);

    @ParameterizedTest
    @CsvSource({"1,1 minute,1 minuta", "2,2 minutes,2 minuty", "5,5 minutes,5 minut", "22,22 minutes,22 minuty"})
    void usesPluralFormsOfEachLanguage(int count, String english, String polish) {
        assertEquals(Map.of("en", english, "pl", polish), messages.render("minutes", Map.of("count", count)));
    }

    @Test
    void showsTimeInItsOwnZone() {
        var time = ZonedDateTime.parse("2026-07-01T20:05:00+09:00[Asia/Tokyo]");
        assertEquals("20:05", messages.render("time", Map.of("time", time)).get("pl"));
    }

    @Test
    void rejectsUnknownKeyAndMissingFiles() {
        assertThrows(IllegalArgumentException.class, () -> messages.render("nope", Map.of()));
        assertThrows(IllegalStateException.class, () -> new Messages(String.class));
    }
}
