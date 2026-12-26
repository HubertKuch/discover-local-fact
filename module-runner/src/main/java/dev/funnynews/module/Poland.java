package dev.funnynews.module;

import dev.funnynews.fact.Area;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Poland divided into small areas, for facts that change from place to place. */
public final class Poland {

    public static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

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

    /** Cells of about 50 km. */
    public static List<Area.Box> cells() {
        var cells = new ArrayList<Area.Box>();
        for (int row = 0; row < ROWS.length; row++) {
            for (int column = firstColumn(row); column <= lastColumn(row); column++) {
                cells.add(box(row, column, column));
            }
        }
        return cells;
    }

    /** Belts from the western to the eastern border, about 50 km high, for facts that depend only on the latitude. */
    public static List<Area.Box> belts() {
        return IntStream.range(0, ROWS.length)
                .mapToObj(row -> box(row, firstColumn(row), lastColumn(row)))
                .toList();
    }

    private static int firstColumn(int row) {
        return (int) Math.floor((ROWS[row][0] - WEST) / WIDTH);
    }

    private static int lastColumn(int row) {
        return (int) Math.floor((ROWS[row][1] - WEST) / WIDTH);
    }

    private static Area.Box box(int row, int firstColumn, int lastColumn) {
        return new Area.Box(
                edge(SOUTH, row, HEIGHT), edge(WEST, firstColumn, WIDTH),
                edge(SOUTH, row + 1, HEIGHT), edge(WEST, lastColumn + 1, WIDTH));
    }

    /** Rounded, so that neighbouring cells share exactly the same edge. */
    private static double edge(double start, int index, double size) {
        return Math.round((start + index * size) * 100) / 100.0;
    }
}
