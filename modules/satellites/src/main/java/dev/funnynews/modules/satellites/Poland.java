package dev.funnynews.modules.satellites;

import dev.funnynews.fact.Area;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Poland divided into cells of about 50 km. Within one cell, a pass looks almost the same. */
final class Poland {

    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

    private static final double SOUTH = 48.95;
    private static final double WEST = 14.05;
    private static final double HEIGHT = 0.5;
    private static final double WIDTH = 0.7;

    /** The western and eastern end of the country in each row of cells, from the south. */
    private static final double[][] ROWS = {
        {18.95, 22.9}, {18.2, 23.1}, {16.2, 23.6}, {14.8, 24.1}, {14.9, 23.9}, {14.6, 23.7},
        {14.5, 23.7}, {14.1, 23.9}, {14.1, 23.95}, {14.2, 23.7}, {14.7, 23.5}, {16.4, 18.9}
    };

    private Poland() {}

    static List<Area.Box> cells() {
        var cells = new ArrayList<Area.Box>();
        for (int row = 0; row < ROWS.length; row++) {
            int first = (int) Math.floor((ROWS[row][0] - WEST) / WIDTH);
            int last = (int) Math.floor((ROWS[row][1] - WEST) / WIDTH);
            for (int column = first; column <= last; column++) {
                cells.add(new Area.Box(
                        edge(SOUTH, row, HEIGHT), edge(WEST, column, WIDTH),
                        edge(SOUTH, row + 1, HEIGHT), edge(WEST, column + 1, WIDTH)));
            }
        }
        return cells;
    }

    /** Rounded, so that neighbouring cells share exactly the same edge. */
    private static double edge(double start, int index, double size) {
        return Math.round((start + index * size) * 100) / 100.0;
    }
}
