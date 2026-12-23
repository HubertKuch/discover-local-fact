package dev.funnynews.modules.skyevents;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Splits the time before and during an event into stages, each with its own text.
 *
 * <p>The stages never mention an hour or "tomorrow", so they are true in every time zone.
 *
 * @param when key used by the messages: days, day, hours or now
 * @param days about how many days are left, used only by "days"
 */
record Countdown(String when, int days, Instant from, Instant to) {

    private static final int DAYS_AHEAD = 7;
    private static final Duration FEW_HOURS = Duration.ofHours(6);

    static List<Countdown> to(Instant start, Instant end) {
        var stages = new ArrayList<Countdown>();
        for (int days = DAYS_AHEAD; days >= 2; days--) {
            // "In about 3 days" means between 2.5 and 3.5 days. The last one reaches down to 24 hours.
            var from = start.minus(Duration.ofHours(days * 24 + 12));
            var to = start.minus(Duration.ofHours(days == 2 ? 24 : days * 24 - 12));
            stages.add(new Countdown("days", days, from, to));
        }
        stages.add(new Countdown("day", 1, start.minus(Duration.ofHours(24)), start.minus(FEW_HOURS)));
        stages.add(new Countdown("hours", 0, start.minus(FEW_HOURS), start));
        stages.add(new Countdown("now", 0, start, end));
        return stages;
    }
}
