package com.zacmods.blockfall.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The grid of locked cells. This is the true state of the board: the world is drawn from it,
 * never the other way round.
 *
 * <p>The grid has the visible rows plus a few hidden rows on top where shapes can sit while
 * entering or turning. Row 0 is the bottom.
 */
public final class Board {
    private final int width;
    private final int visibleHeight;
    private final int totalHeight;
    private final Cell[][] rows; // rows[y][x]

    public Board(int width, int visibleHeight, int hiddenRows) {
        if (width < 4 || visibleHeight < 4 || hiddenRows < 0) {
            throw new IllegalArgumentException("Board too small: " + width + " x " + visibleHeight);
        }
        this.width = width;
        this.visibleHeight = visibleHeight;
        this.totalHeight = visibleHeight + hiddenRows;
        this.rows = new Cell[totalHeight][];
        for (int y = 0; y < totalHeight; y++) {
            rows[y] = emptyRow();
        }
    }

    public int width() {
        return width;
    }

    /** Rows inside the frame. */
    public int visibleHeight() {
        return visibleHeight;
    }

    /** Visible rows plus hidden rows. */
    public int totalHeight() {
        return totalHeight;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < totalHeight;
    }

    public Cell get(int x, int y) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ")");
        }
        return rows[y][x];
    }

    /** Sets a cell. Used by the game, by tests, and when restoring a saved game. */
    public void set(int x, int y, Cell cell) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ")");
        }
        rows[y][x] = cell;
    }

    /** True if the position is inside the grid and empty. */
    public boolean isOpen(int x, int y) {
        return inBounds(x, y) && rows[y][x].isEmpty();
    }

    public boolean isRowFull(int y) {
        for (Cell c : rows[y]) {
            if (c.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean isRowEmpty(int y) {
        for (Cell c : rows[y]) {
            if (!c.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Full rows, lowest first. */
    public int[] fullRows() {
        List<Integer> full = new ArrayList<>();
        for (int y = 0; y < totalHeight; y++) {
            if (isRowFull(y)) {
                full.add(y);
            }
        }
        return full.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Removes the given rows; everything above falls down to fill the gaps. */
    public void removeRows(int[] toRemove) {
        boolean[] remove = new boolean[totalHeight];
        for (int y : toRemove) {
            remove[y] = true;
        }
        int write = 0;
        for (int read = 0; read < totalHeight; read++) {
            if (!remove[read]) {
                rows[write++] = rows[read];
            }
        }
        while (write < totalHeight) {
            rows[write++] = emptyRow();
        }
    }

    /**
     * Pushes the stack up and fills the bottom with rubble rows, one gap per row at the given
     * columns (holes[0] is the bottom row).
     *
     * @return false if anything was pushed out of the top of the grid
     */
    public boolean addRubbleRows(int[] holes) {
        int count = holes.length;
        if (count == 0) {
            return true;
        }
        boolean fits = true;
        for (int y = totalHeight - count; y < totalHeight; y++) {
            if (y >= 0 && !isRowEmpty(y)) {
                fits = false;
            }
        }
        for (int y = totalHeight - 1; y >= count; y--) {
            rows[y] = rows[y - count];
        }
        for (int i = 0; i < count && i < totalHeight; i++) {
            Cell[] row = new Cell[width];
            Arrays.fill(row, Cell.RUBBLE);
            row[Math.floorMod(holes[i], width)] = Cell.EMPTY;
            rows[i] = row;
        }
        return fits;
    }

    public void clear() {
        for (int y = 0; y < totalHeight; y++) {
            rows[y] = emptyRow();
        }
    }

    private Cell[] emptyRow() {
        Cell[] row = new Cell[width];
        Arrays.fill(row, Cell.EMPTY);
        return row;
    }

    /** Text picture of the board, top row first. Handy in test failures. */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int y = totalHeight - 1; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                Cell c = rows[y][x];
                sb.append(c.isEmpty() ? '.' : c == Cell.RUBBLE ? '#' : c.name().charAt(0));
            }
            sb.append(y == visibleHeight ? "  <- hidden rows above" : "").append('\n');
        }
        return sb.toString();
    }
}
