package dev.funnynews.modules.sun;

import dev.funnynews.fact.Fact;
import dev.funnynews.module.FactModule;
import dev.funnynews.module.Messages;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/** How the Sun shapes the day and the year. */
@ApplicationScoped
class SunModule implements FactModule {

    private final Messages messages = new Messages(SunModule.class);
    private final Countdowns countdowns = new Countdowns(messages);
    private final DailyFacts dailyFacts = new DailyFacts(messages);

    @Override
    public String name() {
        return "sun";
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
        return Stream.concat(countdowns.find(now), dailyFacts.find(now)).toList();
    }
}
