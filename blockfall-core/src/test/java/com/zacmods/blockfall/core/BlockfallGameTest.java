package com.zacmods.blockfall.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zacmods.blockfall.core.BlockfallGame.Phase;
import com.zacmods.blockfall.core.GameEvent.GameOver;
import com.zacmods.blockfall.core.GameEvent.LevelUp;
import com.zacmods.blockfall.core.GameEvent.LinesCleared;
import com.zacmods.blockfall.core.GameEvent.PieceLocked;
import com.zacmods.blockfall.core.GameEvent.Reason;
import com.zacmods.blockfall.core.GameEvent.RowsCollapsed;
import com.zacmods.blockfall.core.GameEvent.RubbleAdded;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BlockfallGameTest {

    /** Deals the given shapes in a loop. */
    record FixedSource(List<Shape> shapes, int[] index) implements ShapeSource {
        FixedSource(Shape... shapes) {
            this(List.of(shapes), new int[1]);
        }

        @Override
        public Shape next() {
            return shapes.get(index[0]++ % shapes.size());
        }
    }

    /** Height 18, level 1 (20 ticks per row), default rules. */
    private static BlockfallGame game(Shape... shapes) {
        return game(GameRules.DEFAULT, shapes);
    }

    private static BlockfallGame game(GameRules rules, Shape... shapes) {
        return new BlockfallGame(GameSettings.custom(18, 1).withRules(rules), new FixedSource(shapes), 1234);
    }

    private static void untilFalling(BlockfallGame g) {
        for (int i = 0; i < 200 && g.phase() != Phase.FALLING; i++) {
            g.tick();
        }
        assertEquals(Phase.FALLING, g.phase(), "never reached FALLING; phase " + g.phase());
    }

    private static void ticks(BlockfallGame g, int n) {
        for (int i = 0; i < n; i++) {
            g.tick();
        }
    }

    private static Set<Pos> cells(BlockfallGame g) {
        return new HashSet<>(g.currentPiece().orElseThrow().cells());
    }

    private static Set<Pos> set(int... xy) {
        Set<Pos> out = new HashSet<>();
        for (int i = 0; i < xy.length; i += 2) {
            out.add(new Pos(xy[i], xy[i + 1]));
        }
        return out;
    }

    private static void fillRowExcept(Board b, int y, int... gaps) {
        Set<Integer> skip = new HashSet<>();
        for (int g : gaps) {
            skip.add(g);
        }
        for (int x = 0; x < b.width(); x++) {
            if (!skip.contains(x)) {
                b.set(x, y, Cell.RUBBLE);
            }
        }
    }

    private static <T extends GameEvent> List<T> eventsOf(List<GameEvent> events, Class<T> type) {
        return events.stream().filter(type::isInstance).map(type::cast).toList();
    }

    /** Turns the falling I upright, slides it to column 0 and hard-drops it. */
    private static void dropUprightIAtLeftWall(BlockfallGame g) {
        untilFalling(g);
        g.press(Input.ROTATE_CW);
        g.tick();
        g.press(Input.LEFT);
        ticks(g, 8);
        g.release(Input.LEFT);
        g.press(Input.HARD_DROP);
        g.tick();
    }

    // ------------------------------------------------------------------ entering

    @Test
    void shapeEntersAfterTheEntryDelayAtTheTopCentre() {
        BlockfallGame g = game(Shape.T);
        g.start();
        ticks(g, GameRules.DEFAULT.entryDelay() - 1);
        assertEquals(Phase.ENTERING, g.phase());
        g.tick();
        assertEquals(Phase.FALLING, g.phase());
        // Point down, lowest cell in the top visible row (17), flat side in the first hidden row.
        assertEquals(set(3, 18, 4, 18, 5, 18, 4, 17), cells(g));
    }

    @Test
    void spawnPositionMatchesWhereShapesEnter() {
        for (Shape shape : Shape.values()) {
            BlockfallGame g = game(shape);
            ActivePiece expected = g.spawnPosition(shape);
            g.start();
            untilFalling(g);
            assertEquals(expected, g.currentPiece().orElseThrow(), shape.name());
        }
    }

    @Test
    void nextShapeIsShownWhenAShapeEnters() {
        BlockfallGame g = game(Shape.T, Shape.S, Shape.Z);
        g.start();
        untilFalling(g);
        GameEvent.PieceSpawned spawned = eventsOf(g.drainEvents(), GameEvent.PieceSpawned.class).get(0);
        assertEquals(Shape.T, spawned.shape());
        assertEquals(List.of(Shape.S, Shape.Z), spawned.next());
        assertEquals(List.of(Shape.S, Shape.Z), g.nextShapes());
    }

    @Test
    void earlyHardDropIsIgnoredWhileEntering() {
        BlockfallGame g = game(Shape.T);
        g.start();
        g.press(Input.HARD_DROP);
        untilFalling(g);
        g.tick();
        assertEquals(Phase.FALLING, g.phase());
        assertTrue(cells(g).contains(new Pos(4, 17)));
    }

    // ------------------------------------------------------------------ falling

    @Test
    void levelOneFallsOneRowEveryTwentyTicks() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        int y = g.currentPiece().orElseThrow().y();
        ticks(g, 19);
        assertEquals(y, g.currentPiece().orElseThrow().y());
        g.tick();
        assertEquals(y - 1, g.currentPiece().orElseThrow().y());
    }

    @Test
    void softDropFallsEveryTickAndScoresOnePerRow() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        int y = g.currentPiece().orElseThrow().y();
        g.press(Input.SOFT_DROP);
        ticks(g, 5);
        assertEquals(y - 5, g.currentPiece().orElseThrow().y());
        assertEquals(5, g.score());
    }

    @Test
    void speedStopsRisingAtLevelFifteen() {
        GameRules r = GameRules.DEFAULT;
        assertEquals(20, r.ticksPerRow(1));
        assertEquals(16, r.ticksPerRow(2));
        assertEquals(9, r.ticksPerRow(5));
        assertEquals(4, r.ticksPerRow(10));
        assertEquals(2, r.ticksPerRow(14));
        assertEquals(1, r.ticksPerRow(15));
        assertEquals(1, r.ticksPerRow(40));
        assertEquals(15, GameRules.topSpeedLevel());
    }

    // ------------------------------------------------------------------ left and right

    @Test
    void heldDirectionMovesOnceWaitsThenRepeatsEveryTick() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.LEFT);
        g.tick();
        assertEquals(2, g.currentPiece().orElseThrow().x(), "moves on the press");
        ticks(g, 3);
        assertEquals(2, g.currentPiece().orElseThrow().x(), "waits");
        g.tick();
        assertEquals(1, g.currentPiece().orElseThrow().x(), "starts repeating");
        g.tick();
        assertEquals(0, g.currentPiece().orElseThrow().x());
        g.tick();
        assertEquals(0, g.currentPiece().orElseThrow().x(), "stops at the wall");
    }

    @Test
    void releasingStopsTheRepeat() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.RIGHT);
        g.tick();
        g.release(Input.RIGHT);
        ticks(g, 8);
        assertEquals(4, g.currentPiece().orElseThrow().x());
    }

    @Test
    void quickTapWithinOneTickStillMoves() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.RIGHT);
        g.release(Input.RIGHT);
        g.tick();
        assertEquals(4, g.currentPiece().orElseThrow().x());
        ticks(g, 6);
        assertEquals(4, g.currentPiece().orElseThrow().x(), "no repeat after release");
    }

    @Test
    void repeatedKeyDownFromTheClientDoesNotMoveTwice() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.LEFT);
        g.press(Input.LEFT);
        g.tick();
        assertEquals(2, g.currentPiece().orElseThrow().x());
    }

    // ------------------------------------------------------------------ turning

    @Test
    void iTurnsAgainstTheRightWallByStepping() {
        BlockfallGame g = game(Shape.I);
        g.start();
        untilFalling(g);
        g.press(Input.ROTATE_CW);
        g.tick();
        g.press(Input.RIGHT);
        ticks(g, 10);
        g.release(Input.RIGHT);
        // Upright against the right wall.
        assertTrue(cells(g).stream().allMatch(p -> p.x() == 9), cells(g).toString());

        g.press(Input.ROTATE_CW);
        g.tick();
        // Lying flat again, stepped left to fit: columns 6 to 9 in row 16.
        assertEquals(set(6, 16, 7, 16, 8, 16, 9, 16), cells(g));
    }

    @Test
    void turnThatFitsNowhereDoesNothing() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        Set<Pos> before = cells(g);
        Board b = g.board();
        for (int y = 0; y < b.totalHeight(); y++) {
            for (int x = 0; x < b.width(); x++) {
                if (!before.contains(new Pos(x, y))) {
                    b.set(x, y, Cell.RUBBLE);
                }
            }
        }
        g.press(Input.ROTATE_CW);
        g.tick();
        assertEquals(before, cells(g));
        assertEquals(0, g.currentPiece().orElseThrow().rotation());
    }

    @Test
    void oDoesNotTurn() {
        BlockfallGame g = game(Shape.O);
        g.start();
        untilFalling(g);
        Set<Pos> before = cells(g);
        g.press(Input.ROTATE_CW);
        g.tick();
        assertEquals(before, cells(g));
    }

    @Test
    void turningBothWaysReturnsToTheStart() {
        BlockfallGame g = game(Shape.L);
        g.start();
        untilFalling(g);
        Set<Pos> before = cells(g);
        g.press(Input.ROTATE_CW);
        g.tick();
        g.press(Input.ROTATE_CCW);
        g.tick();
        assertEquals(before, cells(g));
    }

    // ------------------------------------------------------------------ locking

    @Test
    void hardDropLocksAtOnceAndScoresTwoPerRow() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.drainEvents();
        g.press(Input.HARD_DROP);
        g.tick();

        assertEquals(Phase.ENTERING, g.phase());
        assertEquals(34, g.score()); // 17 rows
        assertEquals(Cell.T, g.board().get(4, 0));
        assertEquals(Cell.T, g.board().get(3, 1));
        PieceLocked locked = eventsOf(g.drainEvents(), PieceLocked.class).get(0);
        assertTrue(locked.hardDropped());
    }

    @Test
    void landedShapeLocksAfterTheLockDelay() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.SOFT_DROP);
        while (g.currentPiece().orElseThrow().cells().stream().noneMatch(p -> p.y() == 0)) {
            g.tick();
        }
        g.release(Input.SOFT_DROP);
        // The landing tick counts as the first of the 10.
        ticks(g, GameRules.DEFAULT.lockDelay() - 2);
        assertEquals(Phase.FALLING, g.phase());
        g.tick();
        assertEquals(Phase.ENTERING, g.phase());
    }

    @Test
    void movingALandedShapeRestartsTheLockDelay() {
        assertTrue(ticksToLockWithOneMove(GameRules.DEFAULT) > ticksToLockWithoutMoving(GameRules.DEFAULT));
    }

    @Test
    void lockDelayRestartsAreLimited() {
        GameRules noResets = new GameRules(6, 10, 0, 10, 4, 1, 1, 10, 2, 2);
        assertEquals(ticksToLockWithoutMoving(noResets), ticksToLockWithOneMove(noResets));
    }

    private static int ticksToLockWithoutMoving(GameRules rules) {
        BlockfallGame g = landedT(rules);
        int n = 0;
        while (g.phase() == Phase.FALLING) {
            g.tick();
            n++;
        }
        return n;
    }

    private static int ticksToLockWithOneMove(GameRules rules) {
        BlockfallGame g = landedT(rules);
        ticks(g, 5);
        g.press(Input.LEFT);
        g.release(Input.LEFT);
        int n = 5;
        while (g.phase() == Phase.FALLING) {
            g.tick();
            n++;
        }
        return n;
    }

    private static BlockfallGame landedT(GameRules rules) {
        BlockfallGame g = game(rules, Shape.T);
        g.start();
        untilFalling(g);
        g.press(Input.SOFT_DROP);
        while (g.currentPiece().orElseThrow().cells().stream().noneMatch(p -> p.y() == 0)) {
            g.tick();
        }
        g.release(Input.SOFT_DROP);
        return g;
    }

    // ------------------------------------------------------------------ line clears and score

    @Test
    void oneLineScoresAHundredTimesLevelThenCollapsesAfterTheClearDelay() {
        BlockfallGame g = game(Shape.I);
        fillRowExcept(g.board(), 0, 3, 4, 5, 6);
        g.board().set(0, 1, Cell.Z);
        g.start();
        untilFalling(g);
        g.drainEvents();
        g.press(Input.HARD_DROP);
        g.tick();

        LinesCleared cleared = eventsOf(g.drainEvents(), LinesCleared.class).get(0);
        assertArrayEquals(new int[] {0}, cleared.rows());
        assertEquals(100, cleared.points());
        assertEquals(0, cleared.rubbleToSend());
        assertEquals(Phase.CLEARING, g.phase());
        assertArrayEquals(new int[] {0}, g.clearingRows());

        ticks(g, GameRules.DEFAULT.clearDelay());
        assertEquals(1, eventsOf(g.drainEvents(), RowsCollapsed.class).size());
        assertEquals(Phase.ENTERING, g.phase());
        assertEquals(Cell.Z, g.board().get(0, 0), "the row above fell into place");
        assertEquals(1, g.lines());
    }

    @Test
    void quadScoresSixteenHundredTimesLevelAndSendsThreeRubbleRows() {
        BlockfallGame g = game(Shape.I);
        for (int y = 0; y < 4; y++) {
            fillRowExcept(g.board(), y, 0);
        }
        g.start();
        dropUprightIAtLeftWall(g);

        LinesCleared cleared = eventsOf(g.drainEvents(), LinesCleared.class).get(0);
        assertTrue(cleared.isQuad());
        assertEquals(1600, cleared.points());
        assertEquals(3, cleared.rubbleToSend());
        assertEquals(4, g.lines());
    }

    @Test
    void levelRisesEveryTenLinesAndSpeedsUp() {
        BlockfallGame g = game(Shape.I);
        for (int y = 0; y < 10; y++) {
            fillRowExcept(g.board(), y, 0);
        }
        g.start();
        assertEquals(20, g.ticksPerRow());
        dropUprightIAtLeftWall(g); // 4 lines
        dropUprightIAtLeftWall(g); // 8 lines
        g.drainEvents();
        dropUprightIAtLeftWall(g); // 10 lines

        assertEquals(10, g.lines());
        assertEquals(2, g.level());
        assertEquals(16, g.ticksPerRow());
        assertEquals(List.of(new LevelUp(2)), eventsOf(g.drainEvents(), LevelUp.class));
    }

    // ------------------------------------------------------------------ rubble

    @Test
    void rubbleArrivesBeforeTheNextShapeNotUnderTheFallingOne() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        g.receiveRubble(2);
        assertTrue(g.board().isRowEmpty(0), "not applied while a shape is falling");
        g.press(Input.HARD_DROP);
        g.tick();
        g.drainEvents();
        untilFalling(g);

        RubbleAdded added = eventsOf(g.drainEvents(), RubbleAdded.class).get(0);
        assertEquals(2, added.holes().length);
        for (int y = 0; y < 2; y++) {
            int gaps = 0;
            for (int x = 0; x < 10; x++) {
                if (g.board().get(x, y).isEmpty()) {
                    gaps++;
                } else {
                    assertEquals(Cell.RUBBLE, g.board().get(x, y));
                }
            }
            assertEquals(1, gaps, "row " + y);
        }
        assertEquals(Cell.T, g.board().get(4, 2), "the stack was pushed up two rows");
    }

    @Test
    void rubblePushingTheStackOutOfTheTopEndsTheGame() {
        BlockfallGame g = game(Shape.T);
        g.board().set(0, 19, Cell.Z);
        g.receiveRubble(1);
        g.start();
        ticks(g, 20);
        assertTrue(g.isOver());
        assertEquals(Reason.TOPPED_OUT, eventsOf(g.drainEvents(), GameOver.class).get(0).reason());
    }

    // ------------------------------------------------------------------ game over, pause, stop

    @Test
    void blockedEntryEndsTheGame() {
        BlockfallGame g = game(Shape.T);
        g.board().set(4, 17, Cell.RUBBLE);
        g.start();
        ticks(g, 20);
        assertTrue(g.isOver());
        GameOver over = eventsOf(g.drainEvents(), GameOver.class).get(0);
        assertEquals(Reason.BLOCKED_ENTRY, over.reason());
    }

    @Test
    void pausedGameDoesNothing() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        int y = g.currentPiece().orElseThrow().y();
        g.setPaused(true);
        ticks(g, 100);
        assertEquals(y, g.currentPiece().orElseThrow().y());
        g.setPaused(false);
        ticks(g, 20);
        assertEquals(y - 1, g.currentPiece().orElseThrow().y());
    }

    @Test
    void stopEndsTheGameOnce() {
        BlockfallGame g = game(Shape.T);
        g.start();
        g.stop();
        g.stop();
        List<GameOver> overs = eventsOf(g.drainEvents(), GameOver.class);
        assertEquals(1, overs.size());
        assertEquals(Reason.STOPPED, overs.get(0).reason());
        assertFalse(g.currentPiece().isPresent());
    }

    @Test
    void landingCellsShowWhereTheShapeWouldStop() {
        BlockfallGame g = game(Shape.T);
        g.start();
        untilFalling(g);
        assertEquals(set(3, 1, 4, 1, 5, 1, 4, 0), new HashSet<>(g.landingCells()));
    }

    // ------------------------------------------------------------------ settings and determinism

    @Test
    void presetsUseTheirOwnHeightsAndNeverTwenty() {
        assertEquals(24, Difficulty.EASY.height());
        assertEquals(18, Difficulty.NORMAL.height());
        assertEquals(14, Difficulty.HARD.height());
        assertEquals(1, Difficulty.EASY.startLevel());
        assertEquals(2, Difficulty.NORMAL.startLevel());
        assertEquals(5, Difficulty.HARD.startLevel());
        for (Difficulty d : Difficulty.values()) {
            assertTrue(d.height() != GameSettings.RESERVED_HEIGHT);
        }
        assertThrows(IllegalArgumentException.class, () -> GameSettings.custom(20, 1));
        assertThrows(IllegalArgumentException.class, () -> new GameSettings(12, 18, 1, GameRules.DEFAULT));
    }

    @Test
    void sameSeedAndInputsGiveTheSameGame() {
        assertEquals(playScript(555), playScript(555));
    }

    private static String playScript(long seed) {
        BlockfallGame g = BlockfallGame.create(Difficulty.NORMAL, seed);
        g.receiveRubble(3);
        g.start();
        Input[] cycle = {Input.LEFT, Input.ROTATE_CW, Input.RIGHT, Input.ROTATE_CCW, Input.HARD_DROP};
        for (int t = 0; t < 3000 && !g.isOver(); t++) {
            Input in = cycle[(t / 7) % cycle.length];
            if (t % 7 == 0) {
                g.press(in);
            }
            if (t % 7 == 3) {
                g.release(in);
            }
            if (t == 400) {
                g.receiveRubble(2);
            }
            g.tick();
            assertInstanceOf(List.class, g.drainEvents());
        }
        return g.board() + " score=" + g.score() + " lines=" + g.lines() + " phase=" + g.phase();
    }
}
