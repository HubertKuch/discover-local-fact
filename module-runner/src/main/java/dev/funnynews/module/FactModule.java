package dev.funnynews.module;

import dev.funnynews.fact.Fact;
import java.time.Duration;
import java.util.Collection;

/**
 * A source of facts. Implement it as a CDI bean, nothing else has to change.
 *
 * <p>{@code modules.<name>.enabled=false} switches the module off and removes its facts on the next startup.
 */
public interface FactModule {

    /** Unique and stable, lowercase letters, digits and dashes. */
    String name();

    /** Time between runs. The first run starts together with the application. */
    Duration interval();

    /** Returns all current facts of this module. Throw to keep the previous ones. */
    Collection<Fact> collect() throws Exception;
}
