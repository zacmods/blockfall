package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RewardsAndHighScoresTest {

    @Test
    void noLinesNoRewards() {
        assertTrue(Rewards.forGame(0, 0).isEmpty());
        assertTrue(Rewards.forGame(-3, 2).isEmpty());
    }

    @Test
    void rewardsGrowWithLinesAndQuads() {
        assertEquals(new Rewards(3, 0), Rewards.forGame(1, 0));
        assertEquals(new Rewards(19 * 3, 0), Rewards.forGame(19, 0));
        assertEquals(new Rewards(20 * 3 + 2 * 10, 1), Rewards.forGame(20, 2));
        assertEquals(new Rewards(45 * 3 + 5 * 10, 2), Rewards.forGame(45, 5));
    }

    @Test
    void tableKeepsTheBestFiveHighestFirst() {
        HighScores t = new HighScores();
        assertEquals(1, t.submit(new HighScores.Entry("A", 100, 1, Difficulty.EASY)));
        assertEquals(1, t.submit(new HighScores.Entry("B", 500, 5, Difficulty.HARD)));
        assertEquals(2, t.submit(new HighScores.Entry("C", 300, 3, Difficulty.NORMAL)));
        assertEquals(4, t.submit(new HighScores.Entry("D", 50, 0, Difficulty.EASY)));
        assertEquals(5, t.submit(new HighScores.Entry("E", 10, 0, Difficulty.EASY)));
        assertEquals(0, t.submit(new HighScores.Entry("F", 5, 0, Difficulty.EASY)), "doesn't make the table");
        assertEquals(2, t.submit(new HighScores.Entry("G", 400, 4, Difficulty.EASY)));
        assertEquals(List.of("B", "G", "C", "A", "D"), t.entries().stream().map(HighScores.Entry::player).toList());
        assertEquals(500, t.best());
    }

    @Test
    void tiesKeepTheEarlierGameAheadAndZeroDoesNotCount() {
        HighScores t = new HighScores();
        t.submit(new HighScores.Entry("First", 200, 2, Difficulty.EASY));
        assertEquals(2, t.submit(new HighScores.Entry("Second", 200, 2, Difficulty.EASY)));
        assertEquals(0, t.submit(new HighScores.Entry("Nobody", 0, 0, Difficulty.EASY)));
    }

    @Test
    void savesAndLoadsAndSkipsDamage() {
        HighScores t = new HighScores();
        t.submit(new HighScores.Entry("Zac", 1234, 12, Difficulty.NORMAL));
        t.submit(new HighScores.Entry("Bad|name;x", 99, 1, Difficulty.HARD));
        HighScores loaded = HighScores.load(t.save());
        assertEquals(t.entries(), loaded.entries());
        assertEquals("Bad_name_x", loaded.entries().get(1).player());
        assertEquals(1, HighScores.load("junk;Zac|10|1|EASY;x|y|z|w;").entries().size());
        assertTrue(HighScores.load("").isEmpty());
        assertTrue(HighScores.load(null).isEmpty());
    }
}
