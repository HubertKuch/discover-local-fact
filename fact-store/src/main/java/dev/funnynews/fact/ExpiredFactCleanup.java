package dev.funnynews.fact;

import io.quarkus.scheduler.Scheduled;
import io.smallrye.common.annotation.RunOnVirtualThread;
import java.sql.SQLException;
import org.jboss.logging.Logger;

/** Keeps the promise that expired facts are gone within an hour, see ADR 0006. */
class ExpiredFactCleanup {

    private static final Logger LOG = Logger.getLogger(ExpiredFactCleanup.class);

    private final FactStore facts;

    ExpiredFactCleanup(FactStore facts) {
        this.facts = facts;
    }

    @Scheduled(every = "30m", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    @RunOnVirtualThread
    void run() {
        try {
            LOG.infof("Deleted %d expired facts", facts.deleteExpired());
        } catch (SQLException e) {
            LOG.error("Could not delete expired facts, will try again in the next run", e);
        }
    }
}
