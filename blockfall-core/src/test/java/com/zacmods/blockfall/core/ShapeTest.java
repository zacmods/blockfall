package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShapeTest {

    @Test
    void everyShapeHasFourCellsInsideItsBox() {
        for (Shape s : Shape.values()) {
            for (int r = 0; r < 4; r++) {
                List<Pos> cells = s.cells(r);
                assertEquals(4, new HashSet<>(cells).size(), s + " rotation " + r);
                for (Pos p : cells) {
                    assertTrue(p.x() >= 0 && p.x() < s.box() && p.y() >= 0 && p.y() < s.box(), s + " " + p);
                }
            }
        }
    }

    @Test
    void fourTurnsComeBackToTheStart() {
        for (Shape s : Shape.values()) {
            assertEquals(Set.copyOf(s.cells(0)), Set.copyOf(s.cells(4)));
        }
    }

    @Test
    void oNeverChanges() {
        for (int r = 0; r < 4; r++) {
            assertEquals(Set.copyOf(Shape.O.cells(0)), Set.copyOf(Shape.O.cells(r)));
        }
    }

    @Test
    void tEntersPointDown() {
        // Flat row of three on top, the point under the middle.
        assertEquals(Set.of(new Pos(0, 2), new Pos(1, 2), new Pos(2, 2), new Pos(1, 1)), Set.copyOf(Shape.T.cells(0)));
    }

    @Test
    void jAndLAreMirrorImagesNotTheSameShape() {
        // J enters with its extra cell under the right end, L under the left end.
        assertTrue(Shape.J.cells(0).contains(new Pos(2, 1)));
        assertTrue(Shape.L.cells(0).contains(new Pos(0, 1)));
        for (int r = 0; r < 4; r++) {
            assertFalse(sameUpToShift(Shape.J.cells(r), Shape.L.cells(0)), "J rotation " + r + " looks like L");
        }
    }

    @Test
    void noTwoShapesLookAlikeInAnyRotation() {
        Shape[] all = Shape.values();
        for (int a = 0; a < all.length; a++) {
            for (int b = a + 1; b < all.length; b++) {
                for (int r = 0; r < 4; r++) {
                    assertFalse(sameUpToShift(all[a].cells(r), all[b].cells(0)), all[a] + " vs " + all[b]);
                }
            }
        }
    }

    @Test
    void shapesLeaveTheirOwnCell() {
        assertEquals(Cell.T, Shape.T.cell());
        assertEquals(Cell.I, Shape.I.cell());
    }

    private static boolean sameUpToShift(List<Pos> a, List<Pos> b) {
        return normalise(a).equals(normalise(b));
    }

    private static Set<Pos> normalise(List<Pos> cells) {
        int minX = cells.stream().mapToInt(Pos::x).min().orElseThrow();
        int minY = cells.stream().mapToInt(Pos::y).min().orElseThrow();
        Set<Pos> out = new HashSet<>();
        for (Pos p : cells) {
            out.add(new Pos(p.x() - minX, p.y() - minY));
        }
        return out;
    }
}
