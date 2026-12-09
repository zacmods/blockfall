package com.zacmods.blockfall.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape currently falling: which shape, its rotation, and where its box's bottom-left corner
 * sits on the board. Immutable; moving or turning returns a new piece.
 */
public record ActivePiece(Shape shape, int rotation, int x, int y) {

    public List<Pos> cells() {
        List<Pos> out = new ArrayList<>(4);
        for (Pos p : shape.cells(rotation)) {
            out.add(new Pos(x + p.x(), y + p.y()));
        }
        return out;
    }

    public ActivePiece moved(int dx, int dy) {
        return new ActivePiece(shape, rotation, x + dx, y + dy);
    }

    /** dir is +1 for clockwise, -1 for counterclockwise. */
    public ActivePiece rotated(int dir) {
        return new ActivePiece(shape, Math.floorMod(rotation + dir, 4), x, y);
    }
}
