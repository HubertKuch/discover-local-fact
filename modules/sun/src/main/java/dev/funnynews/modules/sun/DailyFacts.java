package dev.funnynews.modules.sun;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import dev.funnynews.module.Messages;
import dev.funnynews.module.Poland;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What the Sun does today in Poland.
 *
 * <p>All of it depends on the latitude and hardly on the longitude, so the areas are belts across the country.
 */
final class DailyFacts {

    /** From yesterday, whose night may still last, to the day after tomorrow, which the API may ask for before the next run. */
    private static final int FIRST_DAY = -1;
    private static final int LAST_DAY = 2;

    /** Below this altitude, in degrees, the Sun does not brighten the sky at all. */
    private static final double FULL_DARKNESS = -18;

    /** Sunrises start to come earlier within two weeks after the December solstice. In June they get later again. */
    private static final int LATE_SUNRISE_DAYS = 30;

    private final Messages messages;

    DailyFacts(Messages messages) {
        this.messages = messages;
    }

    /** A solstice as a day in Poland. */
    private record Solstice(SunEvent.Kind kind, LocalDate date) {}

    /** One day in one belt, between the solstices around it. On the day of a solstice it is the previous one. */
    private record Day(Area.Box belt, Daylight daylight, LocalDate date, Solstice previous, Solstice next) {

        boolean isGettingLonger() {
            return previous.kind() == SunEvent.Kind.DECEMBER_SOLSTICE;
        }
    }

    Stream<Fact> find(Instant now) {
        var today = LocalDate.ofInstant(now, Poland.ZONE);
        var solstices = SunEvent.seasons(now)
                .filter(SunEvent::isSolstice)
                .map(event -> new Solstice(event.kind(), LocalDate.ofInstant(event.time(), Poland.ZONE)))
                .toList();
        return Poland.belts().stream().flatMap(belt -> {
            var daylight = new Daylight(belt, Poland.ZONE);
            return today.plusDays(FIRST_DAY).datesUntil(today.plusDays(LAST_DAY + 1))
                    .map(date -> day(belt, daylight, date, solstices))
                    .flatMap(this::facts);
        });
    }

    private static Day day(Area.Box belt, Daylight daylight, LocalDate date, List<Solstice> solstices) {
        int next = 0;
        while (!solstices.get(next).date().isAfter(date)) {
            next++;
        }
        return new Day(belt, daylight, date, solstices.get(next - 1), solstices.get(next));
    }

    private Stream<Fact> facts(Day day) {
        return Stream.of(dayLength(day), Optional.of(shadow(day)), lateSunrise(day), brightNight(day))
                .flatMap(Optional::stream);
    }

    /** Silent for a few days around a solstice, when the difference is below a minute. */
    private Optional<Fact> dayLength(Day day) {
        var length = day.daylight().length(day.date());
        if (day.date().equals(day.previous().date())) {
            var message = day.isGettingLonger() ? "shortest-day" : "longest-day";
            return Optional.of(allDay(day, "day-length", message, hoursAndMinutes(minutes(length)), 85));
        }
        long sincePrevious = minutes(length.minus(day.daylight().length(day.previous().date())).abs());
        long untilNext = minutes(length.minus(day.daylight().length(day.next().date())).abs());
        if (sincePrevious == 0 || untilNext == 0) {
            return Optional.empty();
        }
        var message = day.isGettingLonger() ? "days-getting-longer" : "days-getting-shorter";
        var arguments = Map.<String, Object>of(
                "hours", sincePrevious / 60, "minutes", sincePrevious % 60,
                "hoursLeft", untilNext / 60, "minutesLeft", untilNext % 60);
        return Optional.of(allDay(day, "day-length", message, arguments, 50));
    }

    private Fact shadow(Day day) {
        double heights = 1 / Math.tan(Math.toRadians(day.daylight().noonAltitude(day.date())));
        double rounded = Math.round(heights * 10) / 10.0;
        if (rounded > 1) {
            return allDay(day, "shadow", "long-shadow", Map.of("times", rounded), 55);
        }
        if (rounded < 1) {
            return allDay(day, "shadow", "short-shadow", Map.of("percent", Math.round(rounded * 100)), 55);
        }
        return allDay(day, "shadow", "equal-shadow", Map.of(), 65);
    }

    /** After the December solstice, sunrises keep getting later for several days, although the days are already longer. */
    private Optional<Fact> lateSunrise(Day day) {
        var date = day.date();
        var solstice = day.previous().date();
        boolean justAfterSolstice = date.isAfter(solstice) && date.isBefore(solstice.plusDays(LATE_SUNRISE_DAYS));
        if (!day.isGettingLonger() || !justAfterSolstice || !isNextSunriseLater(day.daylight(), date)) {
            return Optional.empty();
        }
        var latest = date.plusDays(1);
        while (isNextSunriseLater(day.daylight(), latest)) {
            latest = latest.plusDays(1);
        }
        return Optional.of(allDay(day, "late-sunrise", "late-sunrise",
                Map.of("latest", latest.atTime(LocalTime.NOON).atZone(Poland.ZONE)), 70));
    }

    /** By the clock on the wall. */
    private static boolean isNextSunriseLater(Daylight daylight, LocalDate date) {
        return clock(daylight.sunrise(date.plusDays(1))).isAfter(clock(daylight.sunrise(date)));
    }

    private static LocalTime clock(Instant instant) {
        return LocalTime.ofInstant(instant, Poland.ZONE);
    }

    private Optional<Fact> brightNight(Day day) {
        if (day.daylight().midnightAltitude(day.date()) <= FULL_DARKNESS) {
            return Optional.empty();
        }
        var noon = day.date().atTime(LocalTime.NOON).atZone(Poland.ZONE).toInstant();
        var morning = day.daylight().sunrise(day.date().plusDays(1));
        return Optional.of(fact(day, "bright-night", "bright-night", Map.of(), noon, morning, 60));
    }

    private Fact allDay(Day day, String id, String message, Map<String, Object> arguments, int score) {
        return fact(day, id, message, arguments,
                day.date().atStartOfDay(Poland.ZONE).toInstant(),
                day.date().plusDays(1).atStartOfDay(Poland.ZONE).toInstant(),
                score);
    }

    private Fact fact(Day day, String id, String message, Map<String, Object> arguments, Instant from, Instant to, int score) {
        return new Fact(
                "%s-%s-%s".formatted(id, day.date(), day.belt().south()),
                messages.render(message, arguments),
                "Astronomy Engine",
                day.belt(),
                from,
                to,
                score);
    }

    private static long minutes(Duration duration) {
        return Math.round(duration.toSeconds() / 60.0);
    }

    private static Map<String, Object> hoursAndMinutes(long minutes) {
        return Map.of("hours", minutes / 60, "minutes", minutes % 60);
    }
}
