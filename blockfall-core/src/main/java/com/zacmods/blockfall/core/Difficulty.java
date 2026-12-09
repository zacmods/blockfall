package com.zacmods.blockfall.core;

/** Board height and starting level for each preset. The width is always 10. */
public enum Difficulty {
    EASY(24, 1),
    NORMAL(18, 2),
    HARD(14, 5);

    private final int height;
    private final int startLevel;

    Difficulty(int height, int startLevel) {
        this.height = height;
        this.startLevel = startLevel;
    }

    public int height() {
        return height;
    }

    public int startLevel() {
        return startLevel;
    }
}
