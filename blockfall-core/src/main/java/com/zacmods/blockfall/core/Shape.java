package com.zacmods.blockfall.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The seven four-block shapes.
 *
 * <p>Each shape lives in a square box (2, 3 or 4 cells wide) and turns inside it. Rotation 0 is
 * the entering orientation. Blockfall's own choice: T, J and L enter flat side up, point down.
 * Rotations 1, 2 and 3 are each a further quarter turn clockwise.
 */
public enum Shape {
    //                spawn cells (x, y) inside the box, y up
    I(4, new int[][] {{0, 2}, {1, 2}, {2, 2}, {3, 2}}),
    O(2, new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}}),
    T(3, new int[][] {{0, 2}, {1, 2}, {2, 2}, {1, 1}}),
    S(3, new int[][] {{1, 2}, {2, 2}, {0, 1}, {1, 1}}),
    Z(3, new int[][] {{0, 2}, {1, 2}, {1, 1}, {2, 1}}),
    J(3, new int[][] {{0, 2}, {1, 2}, {2, 2}, {2, 1}}),
    L(3, new int[][] {{0, 2}, {1, 2}, {2, 2}, {0, 1}});

    private final int box;
    private final List<List<Pos>> rotations;

    Shape(int box, int[][] spawn) {
        this.box = box;
        List<List<Pos>> all = new ArrayList<>(4);
        List<Pos> current = new ArrayList<>();
        for (int[] c : spawn) {
            current.add(new Pos(c[0], c[1]));
        }
        for (int r = 0; r < 4; r++) {
            all.add(List.copyOf(current));
            List<Pos> turned = new ArrayList<>(4);
            for (Pos p : current) {
                // A clockwise quarter turn inside the box, with y pointing up.
                turned.add(new Pos(p.y(), box - 1 - p.x()));
            }
            current = turned;
        }
        this.rotations = List.copyOf(all);
    }

    /** Width and height of the box this shape turns inside. */
    public int box() {
        return box;
    }

    /** The four cells for a rotation (0 to 3), relative to the box's bottom-left corner. */
    public List<Pos> cells(int rotation) {
        return rotations.get(Math.floorMod(rotation, 4));
    }

    /** The lowest occupied row inside the box for a rotation. */
    public int lowestRow(int rotation) {
        int min = Integer.MAX_VALUE;
        for (Pos p : cells(rotation)) {
            min = Math.min(min, p.y());
        }
        return min;
    }

    /** The board cell value this shape leaves behind when it locks. */
    public Cell cell() {
        return Cell.valueOf(name());
    }
}
