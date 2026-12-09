package com.zacmods.blockfall.core;

import java.util.List;

/**
 * What happened during a tick. The Minecraft side drains these after each tick and turns them
 * into display entities, Board Cell blocks, particles and sounds.
 */
public sealed interface GameEvent {

    /** A shape entered the board. {@code next} is the shape now waiting in the sky. */
    record PieceSpawned(Shape shape, List<Pos> cells, List<Shape> next) implements GameEvent {
    }

    /** The falling shape moved or turned this tick. Sent at most once per tick. */
    record PieceMoved(Shape shape, int rotation, List<Pos> cells) implements GameEvent {
    }

    /** The shape locked; place Board Cell blocks at these cells. */
    record PieceLocked(Shape shape, List<Pos> cells, boolean hardDropped) implements GameEvent {
    }

    /**
     * Full rows found; start the flash-and-break effect. The rows collapse after the clear delay
     * with {@link RowsCollapsed}.
     */
    record LinesCleared(int[] rows, long points, int rubbleToSend) implements GameEvent {
        public int count() {
            return rows.length;
        }

        public boolean isQuad() {
            return rows.length == 4;
        }
    }

    /** The cleared rows were removed and everything above them fell. Redraw the stack. */
    record RowsCollapsed(int[] rows) implements GameEvent {
    }

    record LevelUp(int level) implements GameEvent {
    }

    /** Rubble rows pushed in from the bottom. holes[0] is the gap column of the bottom row. */
    record RubbleAdded(int[] holes) implements GameEvent {
    }

    record GameOver(Reason reason, long score, int lines, int level) implements GameEvent {
    }

    enum Reason {
        /** The next shape had no room to enter. */
        BLOCKED_ENTRY,
        /** A shape locked entirely in the hidden rows above the board. */
        LOCKED_ABOVE,
        /** Rubble pushed the stack out of the top. */
        TOPPED_OUT,
        /** The game was stopped from the menu or the base was removed. */
        STOPPED
    }
}
