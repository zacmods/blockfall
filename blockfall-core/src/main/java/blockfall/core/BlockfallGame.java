package blockfall.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * One game of Blockfall, with no Minecraft code. The server calls {@link #tick()} once per world
 * tick, passes player input through {@link #press} and {@link #release}, and after each tick
 * drains {@link #drainEvents()} to update the world.
 *
 * <p>Not thread-safe: use it from the server thread only.
 */
public final class BlockfallGame {

    public enum Phase {
        /** Created but not started. */
        READY,
        /** Waiting for the next shape to drop in from the sky. */
        ENTERING,
        /** A shape is falling and can be controlled. */
        FALLING,
        /** Full rows are holding for the line-clear effect. */
        CLEARING,
        GAME_OVER
    }

    private final GameSettings settings;
    private final GameRules rules;
    private final Board board;
    private final ShapeSource source;
    private final SplitMix64 rng;
    private final Deque<Shape> upcoming = new ArrayDeque<>();
    private final List<GameEvent> events = new ArrayList<>();
    private final List<Input> pendingActions = new ArrayList<>();

    private Phase phase = Phase.READY;
    private boolean paused;
    private ActivePiece piece;
    private int timer;
    private int[] clearingRows;

    private int gravityCounter;
    private int lockTimer;
    private int lockResets;

    private boolean leftHeld;
    private boolean rightHeld;
    private boolean softHeld;
    private int heldDir;       // -1 left, +1 right, 0 none: the direction that repeats
    private int pendingShift;  // a fresh press waiting to move once
    private int repeatTimer;

    private int pendingRubble;
    private long score;
    private int lines;
    private int level;

    public BlockfallGame(GameSettings settings, ShapeSource source, long rngSeed) {
        this.settings = settings;
        this.rules = settings.rules();
        this.board = new Board(settings.width(), settings.height(), rules.hiddenRows());
        this.source = source;
        this.rng = new SplitMix64(rngSeed);
        this.level = settings.startLevel();
    }

    /** A standard game: double-bag shape order, seeded so the game can be replayed or saved. */
    public static BlockfallGame create(Difficulty difficulty, long seed) {
        return new BlockfallGame(GameSettings.of(difficulty), new DoubleBagRandomizer(seed), ~seed);
    }

    // ------------------------------------------------------------------ control

    public void start() {
        if (phase != Phase.READY) {
            throw new IllegalStateException("Game already started");
        }
        while (upcoming.size() < rules.previewCount()) {
            upcoming.add(source.next());
        }
        enterPhase(Phase.ENTERING, rules.entryDelay());
    }

    /** Ends the game now, for example when it is stopped from the menu or the base is broken. */
    public void stop() {
        if (phase != Phase.GAME_OVER) {
            gameOver(GameEvent.Reason.STOPPED);
        }
    }

    /** Paused games ignore ticks. Pause when any of the board's chunks unloads. */
    public void setPaused(boolean paused) {
        this.paused = paused;
        if (paused) {
            releaseAll();
        }
    }

    public void press(Input input) {
        switch (input) {
            case LEFT -> {
                if (!leftHeld) {
                    leftHeld = true;
                    heldDir = -1;
                    pendingShift = -1;
                }
            }
            case RIGHT -> {
                if (!rightHeld) {
                    rightHeld = true;
                    heldDir = 1;
                    pendingShift = 1;
                }
            }
            case SOFT_DROP -> softHeld = true;
            default -> {
                // One-shot actions only count while a shape is falling, so an early tap
                // can't hard-drop the next shape by surprise.
                if (phase == Phase.FALLING && !paused) {
                    pendingActions.add(input);
                }
            }
        }
    }

    public void release(Input input) {
        switch (input) {
            case LEFT -> {
                leftHeld = false;
                if (heldDir == -1) {
                    switchHeldDirection(rightHeld ? 1 : 0);
                }
            }
            case RIGHT -> {
                rightHeld = false;
                if (heldDir == 1) {
                    switchHeldDirection(leftHeld ? -1 : 0);
                }
            }
            case SOFT_DROP -> softHeld = false;
            default -> {
                // Nothing to release for one-shot actions.
            }
        }
    }

    /** Lets go of every held key. Call when the player puts the Remote away or walks out of range. */
    public void releaseAll() {
        leftHeld = false;
        rightHeld = false;
        softHeld = false;
        heldDir = 0;
        pendingShift = 0;
        pendingActions.clear();
    }

    /**
     * Queues rubble rows from an opponent. They are pushed in just before the next shape enters,
     * never under a falling shape.
     */
    public void receiveRubble(int rows) {
        if (rows > 0) {
            pendingRubble += rows;
        }
    }

    // ------------------------------------------------------------------ tick

    public void tick() {
        if (paused) {
            return;
        }
        switch (phase) {
            case ENTERING -> {
                if (--timer <= 0) {
                    spawnNext();
                }
            }
            case FALLING -> tickFalling();
            case CLEARING -> {
                if (--timer <= 0) {
                    board.removeRows(clearingRows);
                    events.add(new GameEvent.RowsCollapsed(clearingRows));
                    clearingRows = null;
                    enterPhase(Phase.ENTERING, rules.entryDelay());
                }
            }
            default -> {
                // READY and GAME_OVER do nothing.
            }
        }
    }

    private void tickFalling() {
        boolean moved = false;

        // 1. Turns and hard drop, in the order pressed.
        List<Input> actions = new ArrayList<>(pendingActions);
        pendingActions.clear();
        for (Input action : actions) {
            switch (action) {
                case ROTATE_CW -> moved |= tryRotate(1);
                case ROTATE_CCW -> moved |= tryRotate(-1);
                case HARD_DROP -> {
                    int rows = dropDistance(piece);
                    piece = piece.moved(0, -rows);
                    score += 2L * rows;
                    lockPiece(true);
                    return;
                }
                default -> {
                }
            }
        }

        // 2. Left and right: one step on press, then repeat while held.
        if (pendingShift != 0) {
            moved |= tryShift(pendingShift);
            pendingShift = 0;
            repeatTimer = rules.repeatDelay();
        } else if (heldDir != 0) {
            if (--repeatTimer <= 0) {
                moved |= tryShift(heldDir);
                repeatTimer = rules.repeatInterval();
            }
        }

        // 3. Gravity.
        int gravity = rules.ticksPerRow(level);
        int ticksPerRow = softHeld ? Math.min(gravity, rules.softDropTicksPerRow()) : gravity;
        if (++gravityCounter >= ticksPerRow) {
            gravityCounter = 0;
            ActivePiece down = piece.moved(0, -1);
            if (fits(down)) {
                piece = down;
                moved = true;
                if (softHeld) {
                    score += 1;
                }
            }
        }

        // 4. Lock delay.
        if (!fits(piece.moved(0, -1))) {
            if (++lockTimer >= rules.lockDelay()) {
                lockPiece(false);
                return;
            }
        } else {
            lockTimer = 0;
        }

        if (moved) {
            events.add(new GameEvent.PieceMoved(piece.shape(), piece.rotation(), piece.cells()));
        }
    }

    // ------------------------------------------------------------------ moves

    private boolean tryShift(int dx) {
        ActivePiece moved = piece.moved(dx, 0);
        if (!fits(moved)) {
            return false;
        }
        piece = moved;
        onSuccessfulMove();
        return true;
    }

    /**
     * Blockfall's own turning: turn in place; if blocked, try one step sideways each way
     * (the turn direction first), then one step up. The I also tries two steps sideways.
     */
    private boolean tryRotate(int dir) {
        if (piece.shape() == Shape.O) {
            return false;
        }
        ActivePiece turned = piece.rotated(dir);
        for (int[] kick : kicks(piece.shape(), dir)) {
            ActivePiece candidate = turned.moved(kick[0], kick[1]);
            if (fits(candidate)) {
                piece = candidate;
                onSuccessfulMove();
                return true;
            }
        }
        return false;
    }

    static int[][] kicks(Shape shape, int dir) {
        if (shape == Shape.I) {
            return new int[][] {{0, 0}, {dir, 0}, {-dir, 0}, {2 * dir, 0}, {-2 * dir, 0}, {0, 1}};
        }
        return new int[][] {{0, 0}, {dir, 0}, {-dir, 0}, {0, 1}};
    }

    /** A landed shape that moves or turns gets a fresh lock delay, a limited number of times. */
    private void onSuccessfulMove() {
        if (lockTimer > 0 && lockResets < rules.maxLockResets()) {
            lockTimer = 0;
            lockResets++;
        }
    }

    private void switchHeldDirection(int dir) {
        // pendingShift is left alone: a tap pressed and released within one tick still moves.
        heldDir = dir;
        repeatTimer = rules.repeatDelay();
    }

    // ------------------------------------------------------------------ phases

    private void spawnNext() {
        if (pendingRubble > 0) {
            int[] holes = new int[pendingRubble];
            for (int i = 0; i < holes.length; i++) {
                holes[i] = rng.nextInt(board.width());
            }
            pendingRubble = 0;
            boolean fits = board.addRubbleRows(holes);
            events.add(new GameEvent.RubbleAdded(holes));
            if (!fits) {
                gameOver(GameEvent.Reason.TOPPED_OUT);
                return;
            }
        }

        Shape shape = upcoming.poll();
        upcoming.add(source.next());

        ActivePiece spawned = spawnPosition(shape);

        if (!fits(spawned)) {
            piece = null;
            gameOver(GameEvent.Reason.BLOCKED_ENTRY);
            return;
        }
        piece = spawned;
        gravityCounter = 0;
        lockTimer = 0;
        lockResets = 0;
        pendingActions.clear();
        if (heldDir != 0 && pendingShift == 0) {
            repeatTimer = rules.repeatDelay();
        }
        phase = Phase.FALLING;
        events.add(new GameEvent.PieceSpawned(shape, piece.cells(), nextShapes()));
    }

    private void lockPiece(boolean hardDropped) {
        List<Pos> cells = piece.cells();
        Cell value = piece.shape().cell();
        boolean allHidden = true;
        for (Pos p : cells) {
            board.set(p.x(), p.y(), value);
            if (p.y() < board.visibleHeight()) {
                allHidden = false;
            }
        }
        events.add(new GameEvent.PieceLocked(piece.shape(), cells, hardDropped));
        piece = null;

        if (allHidden) {
            gameOver(GameEvent.Reason.LOCKED_ABOVE);
            return;
        }

        int[] full = board.fullRows();
        if (full.length == 0) {
            enterPhase(Phase.ENTERING, rules.entryDelay());
            return;
        }

        int n = full.length;
        long points = (long) n * n * 100 * level;
        score += points;
        lines += n;
        events.add(new GameEvent.LinesCleared(full, points, Math.max(0, n - 1)));

        int newLevel = settings.startLevel() + lines / rules.linesPerLevel();
        if (newLevel > level) {
            level = newLevel;
            events.add(new GameEvent.LevelUp(level));
        }

        clearingRows = full;
        enterPhase(Phase.CLEARING, rules.clearDelay());
    }

    private void enterPhase(Phase next, int ticks) {
        phase = next;
        timer = ticks;
    }

    private void gameOver(GameEvent.Reason reason) {
        phase = Phase.GAME_OVER;
        piece = null;
        releaseAll();
        events.add(new GameEvent.GameOver(reason, score, lines, level));
    }

    // ------------------------------------------------------------------ queries

    private boolean fits(ActivePiece p) {
        for (Pos c : p.cells()) {
            if (!board.isOpen(c.x(), c.y())) {
                return false;
            }
        }
        return true;
    }

    private int dropDistance(ActivePiece p) {
        int d = 0;
        while (fits(p.moved(0, -(d + 1)))) {
            d++;
        }
        return d;
    }

    /** Events since the last call, oldest first. */
    public List<GameEvent> drainEvents() {
        List<GameEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    public Phase phase() {
        return phase;
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isOver() {
        return phase == Phase.GAME_OVER;
    }

    /** The grid. The world is drawn from it; restore any cell the world loses from here. */
    public Board board() {
        return board;
    }

    public GameSettings settings() {
        return settings;
    }

    public Optional<ActivePiece> currentPiece() {
        return Optional.ofNullable(piece);
    }

    /**
     * Where a shape enters the board: centred, in its entering orientation, with its lowest cell in
     * the top visible row. The Minecraft side uses this to drop the waiting shape to the right spot.
     */
    public ActivePiece spawnPosition(Shape shape) {
        int x = (board.width() - shape.box()) / 2;
        int y = (board.visibleHeight() - 1) - shape.lowestRow(0);
        return new ActivePiece(shape, 0, x, y);
    }

    /** Where the falling shape would land: for the optional landing marker. Empty if none falling. */
    public List<Pos> landingCells() {
        if (piece == null) {
            return List.of();
        }
        return piece.moved(0, -dropDistance(piece)).cells();
    }

    /** The shapes waiting in the sky, next first. */
    public List<Shape> nextShapes() {
        return Collections.unmodifiableList(new ArrayList<>(upcoming));
    }

    /** Rows currently holding for the line-clear effect, or an empty array. */
    public int[] clearingRows() {
        return clearingRows == null ? new int[0] : clearingRows.clone();
    }

    public long score() {
        return score;
    }

    public int lines() {
        return lines;
    }

    public int level() {
        return level;
    }

    public int ticksPerRow() {
        return rules.ticksPerRow(level);
    }

    public int pendingRubble() {
        return pendingRubble;
    }
}
