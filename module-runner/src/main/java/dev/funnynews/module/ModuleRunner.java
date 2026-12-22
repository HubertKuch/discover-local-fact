package dev.funnynews.module;

import dev.funnynews.fact.FactStore;
import io.quarkus.arc.All;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import io.quarkus.scheduler.Scheduler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.Config;
import org.jboss.logging.Logger;

/** Runs every enabled module on its own schedule. A failing module does not affect the others. */
@ApplicationScoped
class ModuleRunner {

    private static final Logger LOG = Logger.getLogger(ModuleRunner.class);
    private static final Pattern NAME = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private final List<FactModule> modules;
    private final FactStore facts;
    private final Scheduler scheduler;
    private final Config config;

    ModuleRunner(@All List<FactModule> modules, FactStore facts, Scheduler scheduler, Config config) {
        this.modules = modules;
        this.facts = facts;
        this.scheduler = scheduler;
        this.config = config;
    }

    void start(@Observes StartupEvent event) throws SQLException {
        requireValidNames();
        var enabled = modules.stream().filter(this::isEnabled).toList();
        var names = new HashSet<>(enabled.stream().map(FactModule::name).toList());
        int deleted = facts.deleteModulesExcept(names);
        LOG.infof("Enabled modules: %s, deleted %d facts of other modules", names, deleted);
        enabled.forEach(this::schedule);
    }

    private void requireValidNames() {
        var seen = new HashSet<String>();
        for (var module : modules) {
            if (!NAME.matcher(module.name()).matches() || !seen.add(module.name())) {
                throw new IllegalStateException("Invalid or duplicate module name: " + module.name());
            }
        }
    }

    private boolean isEnabled(FactModule module) {
        return config.getOptionalValue("modules." + module.name() + ".enabled", Boolean.class).orElse(true);
    }

    private void schedule(FactModule module) {
        scheduler.newJob("module-" + module.name())
                .setInterval(module.interval().toString())
                .setConcurrentExecution(Scheduled.ConcurrentExecution.SKIP)
                .setTask(execution -> run(module), true)
                .schedule();
    }

    private void run(FactModule module) {
        try {
            var result = facts.replace(module.name(), module.collect());
            LOG.infof("Module %s: %d facts written, %d deleted", module.name(), result.written(), result.deleted());
        } catch (Exception e) {
            LOG.errorf(e, "Module %s failed, its previous facts stay", module.name());
        }
    }
}
