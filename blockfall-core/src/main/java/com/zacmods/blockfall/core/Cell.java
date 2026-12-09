package com.zacmods.blockfall.core;

/**
 * What a board cell holds. The block theme maps each value to a Minecraft material;
 * the game logic never knows about materials.
 */
public enum Cell {
    EMPTY, I, O, T, S, Z, J, L, RUBBLE;

    public boolean isEmpty() {
        return this == EMPTY;
    }
}
