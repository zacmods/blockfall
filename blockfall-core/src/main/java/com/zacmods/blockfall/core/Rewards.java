package com.zacmods.blockfall.core;

/**
 * What a finished game earns in Survival. Earned by clearing lines, so a game that clears nothing
 * earns nothing, and rewards grow with skill rather than time spent.
 *
 * @param experience experience points
 * @param emeralds   emeralds
 */
public record Rewards(int experience, int emeralds) {
    /** Experience per line cleared. */
    public static final int XP_PER_LINE = 3;
    /** Extra experience for each Quad (four lines at once). */
    public static final int XP_PER_QUAD = 10;
    /** Lines needed for each emerald. */
    public static final int LINES_PER_EMERALD = 20;

    public static final Rewards NONE = new Rewards(0, 0);

    public static Rewards forGame(int lines, int quads) {
        if (lines <= 0) {
            return NONE;
        }
        return new Rewards(lines * XP_PER_LINE + Math.max(0, quads) * XP_PER_QUAD, lines / LINES_PER_EMERALD);
    }

    public boolean isEmpty() {
        return experience == 0 && emeralds == 0;
    }
}
