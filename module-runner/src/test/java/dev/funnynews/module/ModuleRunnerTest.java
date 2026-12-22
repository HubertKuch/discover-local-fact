package dev.funnynews.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ModuleRunnerTest {

    @Inject
    AgroalDataSource dataSource;

    @Test
    void failingModuleKeepsItsFactsAndDisabledOneLosesThem() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            while (TestModules.FAILING_RUNS.get() < 2 || !storedFacts().contains("healthy:new")) {
                Thread.sleep(50);
            }
            assertEquals(List.of("failing:old", "healthy:new"), storedFacts());
            assertEquals(0, TestModules.SWITCHED_OFF_RUNS.get());
        });
    }

    private List<String> storedFacts() throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery(
                        "SELECT module || ':' || external_id FROM fact ORDER BY module, external_id")) {
            var facts = new ArrayList<String>();
            while (result.next()) {
                facts.add(result.getString(1));
            }
            return facts;
        }
    }
}
