package com.zacmods.blockfall.core;

/**
 * Timing and rule numbers. All times are in Minecraft ticks (20 per second).
 *
 * @param entryDelay          ticks between a shape locking (or rows collapsing) and the next one entering;
 *                            covers the drop from the sky
 * @param lockDelay           ticks a landed shape waits before locking
 * @param maxLockResets       how many times moving or turning can restart the lock delay, per shape
 * @param clearDelay          ticks full rows hold for the flash-and-break effect before collapsing
 * @param repeatDelay         ticks a held left/right waits before repeating
 * @param repeatInterval      ticks between repeats once repeating
 * @param softDropTicksPerRow fall speed while soft drop is held
 * @param linesPerLevel       lines needed for each level up
 * @param hiddenRows          rows above the board where shapes can sit while entering
 * @param previewCount        how many upcoming shapes are shown (one just above the board, one high in the sky)
 */
public record GameRules(
        int entryDelay,
        int lockDelay,
        int maxLockResets,
        int clearDelay,
        int repeatDelay,
        int repeatInterval,
        int softDropTicksPerRow,
        int linesPerLevel,
        int hiddenRows,
        int previewCount) {

    public static final GameRules DEFAULT = new GameRules(6, 10, 15, 10, 4, 1, 1, 10, 2, 2);

    /** Ticks per row for levels 1 to 15. Level 15 and above fall one row per tick. */
    private static final int[] GRAVITY = {20, 16, 13, 11, 9, 7, 6, 5, 4, 4, 3, 3, 2, 2, 1};

    public GameRules {
        if (lockDelay < 1 || repeatInterval < 1 || softDropTicksPerRow < 1 || linesPerLevel < 1
                || previewCount < 1 || hiddenRows < 2) {
            throw new IllegalArgumentException("Invalid game rules");
        }
    }

    /**
     * Fall speed for a level. One row per tick is as fast as the world can run, so speed stops
     * rising at level 15 while the level itself keeps counting.
     */
    public int ticksPerRow(int level) {
        int i = Math.max(1, level) - 1;
        return i >= GRAVITY.length ? 1 : GRAVITY[i];
    }

    /** The level at which speed stops rising. */
    public static int topSpeedLevel() {
        return GRAVITY.length;
    }
}
