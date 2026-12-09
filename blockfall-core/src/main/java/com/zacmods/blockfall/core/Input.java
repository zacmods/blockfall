package com.zacmods.blockfall.core;

/**
 * Player actions. LEFT, RIGHT and SOFT_DROP are held (press and release); the others act once
 * per press.
 */
public enum Input {
    LEFT(true),
    RIGHT(true),
    SOFT_DROP(true),
    ROTATE_CW(false),
    ROTATE_CCW(false),
    HARD_DROP(false);

    private final boolean held;

    Input(boolean held) {
        this.held = held;
    }

    public boolean isHeld() {
        return held;
    }
}
