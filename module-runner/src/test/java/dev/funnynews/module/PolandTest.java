package dev.funnynews.module;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.funnynews.fact.Area;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PolandTest {

    @ParameterizedTest
    @CsvSource({
        "52.2, 21.0", "50.1, 19.9", "54.4, 18.6", "53.4, 14.6", "49.3, 20.0", "50.0, 22.0",
        "54.1, 22.9", "51.1, 17.0", "49.8, 22.8", "54.6, 18.8", "51.0, 15.0"
    })
    void cellsAndBeltsCoverCitiesExactlyOnce(double latitude, double longitude) {
        assertEquals(1, count(Poland.cells(), latitude, longitude));
        assertEquals(1, count(Poland.belts(), latitude, longitude));
    }

    private static long count(List<Area.Box> areas, double latitude, double longitude) {
        return areas.stream()
                .filter(area -> area.south() <= latitude && latitude <= area.north())
                .filter(area -> area.west() <= longitude && longitude <= area.east())
                .count();
    }
}
