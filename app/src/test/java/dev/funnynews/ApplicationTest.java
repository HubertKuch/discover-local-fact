package dev.funnynews;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.SQLException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Checks only that the assembled application runs its modules. Each part has its own tests. */
@QuarkusTest
class ApplicationTest {

    @Inject
    AgroalDataSource dataSource;

    @Test
    void storesFactsOfInstalledModules() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            while (countFacts() == 0) {
                Thread.sleep(50);
            }
        });
    }

    private int countFacts() throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT count(*) FROM fact WHERE module = 'moon'")) {
            result.next();
            return result.getInt(1);
        }
    }
}
