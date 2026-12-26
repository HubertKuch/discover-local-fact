package dev.funnynews.modules.sun;

import dev.funnynews.fact.Fact;
import dev.funnynews.module.Messages;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/**
 * Counts down to the next solstice or equinox, and to the Earth being closest to or farthest from the Sun.
 *
 * <p>The facts are global, so the texts never say "today" or "tomorrow".
 */
final class Countdowns {

    /** An event counts as "now" from 12 hours before it to 12 hours after it. */
    private static final Duration HALF_DAY = Duration.ofHours(12);

    /** Seasons are always announced, the distance to the Sun is interesting only when it is about to turn. */
    private static final int DISTANCE_DAYS_AHEAD = 14;

    /** The API looks 24 hours ahead and the module runs every 12 hours. */
    private static final int STAGES = 3;

    private final Messages messages;

    Countdowns(Messages messages) {
        this.messages = messages;
    }

    Stream<Fact> find(Instant now) {
        // Starts half a day back, to keep an event that has just passed.
        var from = now.minus(HALF_DAY);
        var season = SunEvent.seasons(now).filter(event -> event.time().isAfter(from)).findFirst().orElseThrow();
        var distance = SunEvent.nextPerihelionOrAphelion(from);
        return Stream.concat(
                countdown(season, now),
                daysLeft(distance, now) <= DISTANCE_DAYS_AHEAD ? countdown(distance, now) : Stream.empty());
    }

    private Stream<Fact> countdown(SunEvent event, Instant now) {
        long days = daysLeft(event, now);
        return LongStream.rangeClosed(Math.max(0, days - STAGES + 1), days).mapToObj(left -> fact(event, left));
    }

    /** "In about 3 days" means between 2.5 and 3.5 days. */
    private static long daysLeft(SunEvent event, Instant now) {
        return Duration.between(now, end(event)).toDays();
    }

    /** The end of the time when the event counts as "now". */
    private static Instant end(SunEvent event) {
        return event.time().truncatedTo(ChronoUnit.HOURS).plus(HALF_DAY);
    }

    private Fact fact(SunEvent event, long days) {
        var message = event.kind().name().toLowerCase(Locale.ROOT).replace('_', '-');
        var validTo = end(event).minus(Duration.ofDays(days));
        return new Fact(
                "%s-%s-%d".formatted(message, LocalDate.ofInstant(event.time(), ZoneOffset.UTC), days),
                messages.render(message, Map.of("days", days)),
                "Astronomy Engine",
                null,
                validTo.minus(Duration.ofDays(1)),
                validTo,
                (int) Math.max(40, 85 - 5 * days));
    }
}
