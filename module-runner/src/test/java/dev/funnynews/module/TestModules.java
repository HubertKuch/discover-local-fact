package dev.funnynews.module;

import dev.funnynews.fact.Fact;
import dev.funnynews.fact.FactStore;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Named;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

/** Modules that exist only in tests, with facts left over from a previous run of the application. */
@ApplicationScoped
class TestModules {

    static final AtomicInteger FAILING_RUNS = new AtomicInteger();
    static final AtomicInteger SWITCHED_OFF_RUNS = new AtomicInteger();

    void leaveFactsFromPreviousRun(@Observes @Priority(1) StartupEvent event, FactStore store) throws SQLException {
        for (var module : List.of("healthy", "failing", "switched-off", "removed-from-code")) {
            store.replace(module, List.of(fact("old")));
        }
    }

    @Produces
    @ApplicationScoped
    @Named("healthy")
    FactModule healthy() {
        return module("healthy", () -> List.of(fact("new")));
    }

    @Produces
    @ApplicationScoped
    @Named("failing")
    FactModule failing() {
        return module("failing", () -> {
            FAILING_RUNS.incrementAndGet();
            throw new IllegalStateException("Source is down");
        });
    }

    @Produces
    @ApplicationScoped
    @Named("switched-off")
    FactModule switchedOff() {
        return module("switched-off", () -> {
            SWITCHED_OFF_RUNS.incrementAndGet();
            return List.of(fact("new"));
        });
    }

    private static FactModule module(String name, Callable<Collection<Fact>> source) {
        return new FactModule() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Duration interval() {
                return Duration.ofSeconds(1);
            }

            @Override
            public Collection<Fact> collect() throws Exception {
                return source.call();
            }
        };
    }

    private static Fact fact(String id) {
        var now = Instant.now();
        return new Fact(id, Map.of("en", "Text"), "Source", null, now, now.plusSeconds(3600), 50);
    }
}
