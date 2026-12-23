package dev.funnynews.modules.skyevents;

import dev.funnynews.fact.Fact;
import dev.funnynews.module.FactModule;
import dev.funnynews.module.Messages;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/** Rare things in the sky: eclipses and planets that meet the Moon or each other. */
@ApplicationScoped
class SkyEventsModule implements FactModule {

    private final Messages messages = new Messages(SkyEventsModule.class);
    private final Eclipses eclipses = new Eclipses(messages);
    private final Meetings meetings = new Meetings(messages);

    @Override
    public String name() {
        return "sky-events";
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
        return Stream.concat(eclipses.find(now).stream(), meetings.find(now).stream()).toList();
    }
}
