package com.zacmods.blockfall.core;

/** Everything needed to set up a game. */
public record GameSettings(int width, int height, int startLevel, GameRules rules) {
    public static final int WIDTH = 10;
    public static final int MIN_HEIGHT = 8;
    public static final int MAX_HEIGHT = 40;
    /** Height no Blockfall board uses, to stay clear of the classic 10 x 20 board. */
    public static final int RESERVED_HEIGHT = 20;

    public GameSettings {
        if (width != WIDTH) {
            throw new IllegalArgumentException("Blockfall boards are " + WIDTH + " wide");
        }
        if (height < MIN_HEIGHT || height > MAX_HEIGHT) {
            throw new IllegalArgumentException("Height must be " + MIN_HEIGHT + " to " + MAX_HEIGHT);
        }
        if (height == RESERVED_HEIGHT) {
            throw new IllegalArgumentException("Height " + RESERVED_HEIGHT + " is not used; pick another");
        }
        if (startLevel < 1) {
            throw new IllegalArgumentException("Start level must be at least 1");
        }
        if (rules == null) {
            throw new IllegalArgumentException("rules is required");
        }
    }

    public static GameSettings of(Difficulty difficulty) {
        return new GameSettings(WIDTH, difficulty.height(), difficulty.startLevel(), GameRules.DEFAULT);
    }

    /** For the later "Custom" option. */
    public static GameSettings custom(int height, int startLevel) {
        return new GameSettings(WIDTH, height, startLevel, GameRules.DEFAULT);
    }

    public GameSettings withRules(GameRules newRules) {
        return new GameSettings(width, height, startLevel, newRules);
    }
}
