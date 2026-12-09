package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SaveLoadTest {

    /** The same scripted player for any game, driven by the tick number. */
    private static void play(BlockfallGame g, int fromTick, int toTick) {
        Input[] cycle = {Input.LEFT, Input.ROTATE_CW, Input.RIGHT, Input.SOFT_DROP, Input.ROTATE_CCW, Input.HARD_DROP};
        for (int t = fromTick; t < toTick && !g.isOver(); t++) {
            Input in = cycle[(t / 9) % cycle.length];
            if (t % 9 == 0) {
                g.press(in);
            }
            if (t % 9 == 4) {
                g.release(in);
            }
            if (t % 500 == 250) {
                g.receiveRubble(2);
            }
            g.tick();
            g.drainEvents();
        }
    }

    @Test
    void savingALoadedGameGivesTheSameText() {
        BlockfallGame g = BlockfallGame.create(Difficulty.NORMAL, 77);
        g.start();
        play(g, 0, 700);
        String saved = g.save();
        assertEquals(saved, BlockfallGame.load(saved).save());
    }

    @Test
    void aLoadedGameCarriesOnExactlyLikeTheOriginal() {
        for (long seed : new long[] {1, 2, 3, 99, 1234}) {
            for (int saveAt : new int[] {6, 13, 400, 777}) {
                BlockfallGame original = BlockfallGame.create(Difficulty.HARD, seed);
                original.start();
                play(original, 0, saveAt);
                original.releaseAll(); // held keys aren't saved, so the original lets go too
                BlockfallGame loaded = BlockfallGame.load(original.save());

                play(original, saveAt + 1000, saveAt + 3000);
                play(loaded, saveAt + 1000, saveAt + 3000);
                assertEquals(original.save(), loaded.save(), "seed " + seed + ", saved at tick " + saveAt);
            }
        }
    }

    @Test
    void savesEveryPhase() {
        BlockfallGame g = BlockfallGame.create(Difficulty.EASY, 5);
        assertEquals(BlockfallGame.Phase.READY, BlockfallGame.load(g.save()).phase());
        g.start();
        assertEquals(BlockfallGame.Phase.ENTERING, BlockfallGame.load(g.save()).phase());
        play(g, 0, 20);
        assertEquals(g.phase(), BlockfallGame.load(g.save()).phase());
        g.setPaused(true);
        assertTrue(BlockfallGame.load(g.save()).isPaused());
        g.stop();
        assertTrue(BlockfallGame.load(g.save()).isOver());
    }

    @Test
    void keepsScoreLinesLevelAndBoard() {
        BlockfallGame g = BlockfallGame.create(Difficulty.NORMAL, 11);
        g.start();
        play(g, 0, 2500);
        BlockfallGame loaded = BlockfallGame.load(g.save());
        assertEquals(g.score(), loaded.score());
        assertEquals(g.lines(), loaded.lines());
        assertEquals(g.level(), loaded.level());
        assertEquals(g.board().toString(), loaded.board().toString());
        assertEquals(g.nextShapes(), loaded.nextShapes());
        assertEquals(g.currentPiece(), loaded.currentPiece());
    }

    @Test
    void anOlderSaveWithOneUpcomingShapeFillsUpToTwo() {
        BlockfallGame g = BlockfallGame.create(Difficulty.NORMAL, 8);
        g.start();
        play(g, 0, 30);
        String saved = g.save();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("upcoming=([A-Z]+);").matcher(saved);
        assertTrue(m.find());
        String older = saved.replace(m.group(0), "upcoming=" + m.group(1).charAt(0) + ";");
        BlockfallGame loaded = BlockfallGame.load(older);
        assertEquals(1, loaded.nextShapes().size());
        loaded.press(Input.HARD_DROP);
        for (int i = 0; i < 40 && loaded.phase() != BlockfallGame.Phase.FALLING || i < 2; i++) {
            loaded.tick();
        }
        assertEquals(2, loaded.nextShapes().size());
    }

    @Test
    void damagedOrUnknownSavesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> BlockfallGame.load(""));
        assertThrows(IllegalArgumentException.class, () -> BlockfallGame.load("v=99;"));
        BlockfallGame g = BlockfallGame.create(Difficulty.NORMAL, 3);
        g.start();
        play(g, 0, 50);
        String saved = g.save();
        assertThrows(IllegalArgumentException.class, () -> BlockfallGame.load(saved.replace("board=", "board=xx")));
        assertThrows(IllegalArgumentException.class, () -> BlockfallGame.load(saved.replace("phase=", "phase=NOPE")));
    }
}
