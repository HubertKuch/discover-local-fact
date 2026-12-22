package dev.funnynews;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ApplicationTest {

    @Inject
    AgroalDataSource dataSource;

    @Test
    void startsWithoutAnyModuleAndCreatesTheFactTable() throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT count(*) FROM fact")) {
            result.next();
            assertEquals(0, result.getInt(1));
        }
    }
}
