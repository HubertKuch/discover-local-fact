package dev.funnynews.modules.moon;

import dev.funnynews.fact.Fact;
import dev.funnynews.module.FactModule;
import dev.funnynews.module.Messages;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.shredzone.commons.suncalc.MoonPhase;

/**
 * Counts down to the next full moon and new moon.
 *
 * <p>A phase happens at the same moment everywhere, so the facts are global. The texts never say "today" or
 * "tomorrow", because those depend on the time zone of the reader.
 */
@ApplicationScoped
class MoonModule implements FactModule {

    private static final int DAYS_AHEAD = 5;

    /** The phase counts as "now" from 12 hours before it to 12 hours after it. */
    private static final Duration HALF_DAY = Duration.ofHours(12);

    private final Messages messages = new Messages(MoonModule.class);

    @Override
    public String name() {
        return "moon";
    }

    @Override
    public Duration interval() {
        return Duration.ofHours(12);
    }

    @Override
    public Collection<Fact> collect() {
        return collect(Instant.now());
    }

    List<Fact> collect(Instant now) {
        var fullMoon = next(MoonPhase.Phase.FULL_MOON, now);
        var newMoon = next(MoonPhase.Phase.NEW_MOON, now);
        return Stream.concat(
                        countdown("full-moon", fullMoon.isSuperMoon() ? "supermoon" : "full-moon", fullMoon, 90),
                        countdown("new-moon", "new-moon", newMoon, 60))
                .toList();
    }

    /** Starts half a day back, to keep a phase that has just passed. */
    private static MoonPhase next(MoonPhase.Phase phase, Instant now) {
        return MoonPhase.compute().on(now.minus(HALF_DAY)).utc().phase(phase).execute();
    }

    /** Each fact is valid for 24 hours. The closer to the phase, the higher the score. */
    private Stream<Fact> countdown(String id, String message, MoonPhase phase, int score) {
        // Full hours, because the library can be a few minutes off and results differ slightly between runs.
        var time = phase.getTime().toInstant().truncatedTo(ChronoUnit.HOURS);
        var date = LocalDate.ofInstant(time, ZoneOffset.UTC);
        return IntStream.rangeClosed(0, DAYS_AHEAD).mapToObj(days -> {
            var start = time.minus(HALF_DAY).minus(Duration.ofDays(days));
            return new Fact(
                    id + "-" + date + "-" + days,
                    messages.render(message, Map.of("days", days)),
                    "commons-suncalc",
                    null,
                    start,
                    start.plus(Duration.ofDays(1)),
                    score - 10 * days);
        });
    }
}
