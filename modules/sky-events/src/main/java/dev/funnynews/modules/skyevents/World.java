package dev.funnynews.modules.skyevents;

import dev.funnynews.fact.Area;
import io.github.cosinekitty.astronomy.Observer;
import java.util.ArrayList;
import java.util.List;

/** The inhabited world divided into cells of 5 degrees. */
final class World {

    private static final int SIZE = 5;
    private static final int ROWS = 27;
    private static final int COLUMNS = 360 / SIZE;

    private World() {}

    static List<Area.Box> cells() {
        var cells = new ArrayList<Area.Box>();
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                cells.add(new Area.Box(latitude(row), longitude(column), latitude(row + 1), longitude(column + 1)));
            }
        }
        return cells;
    }

    static Observer middle(Area.Box cell) {
        return new Observer((cell.south() + cell.north()) / 2, (cell.west() + cell.east()) / 2, 0);
    }

    /** From 65.05 S to 69.95 N. */
    private static double latitude(int row) {
        return (row * SIZE * 100 - 6505) / 100.0;
    }

    /** The first and the last edge stay at 180 degrees, where the map ends. */
    private static double longitude(int column) {
        return column == 0 ? -180 : column == COLUMNS ? 180 : (column * SIZE * 100 - 18005) / 100.0;
    }
}
