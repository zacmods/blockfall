package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BoardTest {

    private static void fillRow(Board b, int y, Cell c) {
        for (int x = 0; x < b.width(); x++) {
            b.set(x, y, c);
        }
    }

    @Test
    void outsideTheGridIsNeverOpen() {
        Board b = new Board(10, 18, 2);
        assertFalse(b.isOpen(-1, 0));
        assertFalse(b.isOpen(10, 0));
        assertFalse(b.isOpen(0, -1));
        assertFalse(b.isOpen(0, 20));
        assertTrue(b.isOpen(0, 19)); // top hidden row
    }

    @Test
    void findsFullRowsLowestFirst() {
        Board b = new Board(10, 18, 2);
        fillRow(b, 3, Cell.T);
        fillRow(b, 0, Cell.I);
        fillRow(b, 1, Cell.O);
        b.set(4, 1, Cell.EMPTY);
        assertArrayEquals(new int[] {0, 3}, b.fullRows());
    }

    @Test
    void removingRowsDropsEverythingAbove() {
        Board b = new Board(10, 18, 2);
        fillRow(b, 0, Cell.I);
        b.set(2, 1, Cell.S);
        fillRow(b, 2, Cell.I);
        b.set(7, 3, Cell.Z);

        b.removeRows(new int[] {0, 2});

        assertEquals(Cell.S, b.get(2, 0));
        assertEquals(Cell.Z, b.get(7, 1));
        for (int y = 2; y < b.totalHeight(); y++) {
            assertTrue(b.isRowEmpty(y), "row " + y);
        }
    }

    @Test
    void rubblePushesTheStackUpWithOneGapPerRow() {
        Board b = new Board(10, 18, 2);
        b.set(5, 0, Cell.L);

        assertTrue(b.addRubbleRows(new int[] {3, 8}));

        assertEquals(Cell.EMPTY, b.get(3, 0));
        assertEquals(Cell.RUBBLE, b.get(4, 0));
        assertEquals(Cell.EMPTY, b.get(8, 1));
        assertEquals(Cell.RUBBLE, b.get(3, 1));
        assertEquals(Cell.L, b.get(5, 2));
        assertFalse(b.isRowFull(0));
    }

    @Test
    void rubbleReportsPushingCellsOutOfTheTop() {
        Board b = new Board(10, 18, 2);
        b.set(0, 19, Cell.T);
        assertFalse(b.addRubbleRows(new int[] {0}));
    }
}
