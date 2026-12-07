package blockfall.fabric.block.entity;

import blockfall.core.BlockfallGame;
import blockfall.core.Board;
import blockfall.core.Cell;
import blockfall.core.Difficulty;
import blockfall.core.GameEvent;
import blockfall.core.GameRules;
import blockfall.core.GameSettings;
import blockfall.core.Input;
import blockfall.fabric.block.BoardCellBlock;
import blockfall.fabric.block.CellMaterial;
import blockfall.fabric.block.GameBaseBlock;
import blockfall.fabric.block.ModBlocks;
import blockfall.fabric.game.BoardGeometry;
import blockfall.fabric.game.BoardSettings;
import blockfall.fabric.game.FrameStyle;
import blockfall.fabric.game.BoardVisuals;
import blockfall.fabric.game.LoadedBases;
import blockfall.fabric.network.RemoteControl;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Runs one game of Blockfall and keeps the world in step with it.
 *
 * <p>The game's own grid is always the truth. Every tick, each board square in the world is set to
 * what the grid says, so a cell that went missing is put back and a stray block in the playfield is
 * broken (and drops as an item). Stage 3 draws the falling shape with Board Cell blocks too; stage 5
 * swaps that for smooth display entities.
 *
 * <p>Saving a game in progress comes in stage 7. Until then only the board's size is saved, so that
 * after a reload the leftover frame and cells are removed instead of being stuck in the world.
 */
public class GameBaseBlockEntity extends BlockEntity {
	/** How far away players can be to get messages from this board, and to control it by command. */
	public static final int RANGE = 64;
	private static final int FRAME_CHECK_INTERVAL = 20;
	private static final int CONTROLLER_CHECK_INTERVAL = 10;
	private static final int STRAY_SWEEP_INTERVAL = 100;
	private static final int CRUMBLE_INTERVAL = 2;

	@Nullable
	private BlockfallGame game;
	/** Visible height of the built board, or 0 if nothing is built. Saved. */
	private int builtHeight;
	private boolean firstTick = true;
	private boolean releaseSoftDropAfterTick;
	private int frameCheckTimer;
	/** The last player who sent Remote input, while their keys might still be held. */
	@Nullable
	private UUID controller;
	private int controllerCheckTimer;
	private final BoardVisuals visuals;
	/** The setup-menu choices. Saved. */
	private BoardSettings settings = BoardSettings.DEFAULT;
	private int straySweepTimer;
	/** After a game ends, the final stack, removed a row at a time from the top. */
	@Nullable
	private Board crumbleBoard;
	private int crumbleTimer;
	/** Set while the board is ready and waiting for the first game key. */
	@Nullable
	private Difficulty readyDifficulty;
	/** Ticks left in the 3-2-1 countdown, or -1 when not counting down. */
	private int countdown = -1;
	private static final int COUNTDOWN_TICKS = 60;
	private static final String READY_TEXT = "Ready\n\nPress a game key\nwith the Remote\nto start";

	public GameBaseBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.GAME_BASE, pos, state);
		this.visuals = new BoardVisuals(pos);
	}

	// ------------------------------------------------------------------ ticking

	public static void serverTick(Level level, BlockPos pos, BlockState state, GameBaseBlockEntity base) {
		if (level instanceof ServerLevel serverLevel) {
			base.tickServer(serverLevel);
		}
	}

	private void tickServer(ServerLevel level) {
		if (firstTick) {
			firstTick = false;
			LoadedBases.add(this);
			if (game == null && builtHeight > 0) {
				// Loaded from disk with a board but no game (games aren't saved until stage 7).
				tearDown(level);
			}
		}
		if (--straySweepTimer <= 0) {
			// Display entities saved with the chunk before a reload; they load a little after the base.
			straySweepTimer = STRAY_SWEEP_INTERVAL;
			visuals.sweepStrays(level);
		}
		if (builtHeight > 0 && settings.frame() == FrameStyle.BASE_ONLY) {
			visuals.markSideWalls(level, geometry(builtHeight));
		}
		if (game == null) {
			if (builtHeight > 0) {
				tickCountdown(level);
				if (game != null) {
					return; // just started; it draws from the next tick
				}
				tickCrumble(level);
				drawPlayfield(level);
				visuals.update(level, geometry(builtHeight), null);
			}
			return;
		}

		checkController(level);
		game.tick();
		if (releaseSoftDropAfterTick) {
			game.release(Input.SOFT_DROP);
			releaseSoftDropAfterTick = false;
		}

		BoardGeometry geometry = geometry(builtHeight);
		boolean over = false;
		for (GameEvent event : game.drainEvents()) {
			visuals.onEvent(level, geometry, game, event);
			over |= handleEvent(level, event);
		}

		if (over) {
			crumbleBoard = game.board();
			crumbleTimer = 0;
			game = null;
		}

		drawPlayfield(level);
		visuals.update(level, geometry, game);
		if (--frameCheckTimer <= 0) {
			frameCheckTimer = FRAME_CHECK_INTERVAL;
			drawFrame(level);
		}
	}

	/** 3, 2, 1, go: a second each, shown on the score text and the action bar, with a note each second. */
	private void tickCountdown(ServerLevel level) {
		if (countdown < 0 || readyDifficulty == null) {
			return;
		}
		BoardGeometry geometry = geometry(builtHeight);
		if (countdown % 20 == 0 && countdown > 0) {
			String number = String.valueOf(countdown / 20);
			visuals.setIdleText(number);
			overlayNearby(level, Component.literal(number));
			visuals.countdownSound(level, geometry, false);
		}
		if (countdown == 0) {
			Difficulty difficulty = readyDifficulty;
			readyDifficulty = null;
			countdown = -1;
			overlayNearby(level, Component.literal("Go!"));
			visuals.countdownSound(level, geometry, true);
			game = BlockfallGame.create(difficulty, level.getRandom().nextLong());
			game.start();
			return;
		}
		countdown--;
	}

	/** Game-over effect: the stack breaks away from the top, one row every couple of ticks. */
	private void tickCrumble(ServerLevel level) {
		if (crumbleBoard == null || --crumbleTimer > 0) {
			return;
		}
		crumbleTimer = CRUMBLE_INTERVAL;
		BoardGeometry geometry = geometry(builtHeight);
		for (int y = crumbleBoard.totalHeight() - 1; y >= 0; y--) {
			if (crumbleBoard.isRowEmpty(y)) {
				continue;
			}
			for (int x = 0; x < crumbleBoard.width(); x++) {
				Cell cell = crumbleBoard.get(x, y);
				if (!cell.isEmpty()) {
					visuals.crumble(level, geometry.cell(x, y), cell);
					crumbleBoard.set(x, y, Cell.EMPTY);
				}
			}
			visuals.crumbleSound(level, geometry.cell(geometry.width() / 2, y));
			return;
		}
		crumbleBoard = null;
	}

	/** Returns true if the game ended. */
	private boolean handleEvent(ServerLevel level, GameEvent event) {
		switch (event) {
			case GameEvent.LinesCleared cleared -> {
				String text = cleared.isQuad()
						? "Quad! +" + cleared.points()
						: cleared.count() + (cleared.count() == 1 ? " line" : " lines") + " +" + cleared.points();
				overlayNearby(level, Component.literal(text));
			}
			case GameEvent.LevelUp up -> overlayNearby(level, Component.literal("Level " + up.level()));
			case GameEvent.GameOver over -> {
				String what = over.reason() == GameEvent.Reason.STOPPED ? "game stopped" : "game over";
				messageNearby(level, Component.literal("Blockfall " + what + ": score " + over.score()
						+ ", " + over.lines() + " lines, level " + over.level() + "."));
				return true;
			}
			default -> {
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ controls

	/** True while a frame is standing, with or without a game on it. */
	public boolean hasBoard() {
		return builtHeight > 0;
	}

	/** Removes the frame and any cells, leaving just the base. */
	public void putAway(ServerLevel level) {
		tearDown(level);
	}

	public boolean isRunning() {
		return game != null && !game.isOver();
	}

	@Nullable
	public BlockfallGame game() {
		return game;
	}

	/**
	 * Builds the board if needed and starts a new game. Returns a message for the player: why it
	 * couldn't start, or null if it started.
	 */
	@Nullable
	public BoardSettings settings() {
		return settings;
	}

	/**
	 * Takes the setup menu's choices. A new frame style shows straight away; a new difficulty takes
	 * effect (rebuilding the board at its new height) the next time the board is made ready.
	 */
	public void applySettings(BoardSettings newSettings) {
		settings = newSettings;
		visuals.setTheme(newSettings.theme());
		visuals.setMarkerEnabled(newSettings.landingMarker());
		frameCheckTimer = 0;
		setChanged();
	}

	/** Builds the board for the saved settings and waits for the first game key. */
	@Nullable
	public Component prepare(ServerLevel level) {
		return start(level, settings.difficulty());
	}

	public Component start(ServerLevel level, Difficulty difficulty) {
		if (isRunning()) {
			return Component.literal("A game is already running on this board. Use /blockfall stop first.");
		}
		if (countdown >= 0) {
			return Component.literal("The game is about to start.");
		}
		if (settings.difficulty() != difficulty) {
			applySettings(settings.withDifficulty(difficulty));
		}
		if (builtHeight != difficulty.height()) {
			if (builtHeight > 0) {
				tearDown(level);
			}
			BoardGeometry geometry = geometry(difficulty.height());
			Component problem = checkClear(level, geometry);
			if (problem != null) {
				return problem;
			}
			builtHeight = difficulty.height();
			setChanged();
			frameCheckTimer = 0;
			drawFrame(level);
		}
		// The board waits for the player to get into position: the first game key starts a countdown.
		crumbleBoard = null;
		game = null;
		readyDifficulty = difficulty;
		countdown = -1;
		visuals.setIdleText(READY_TEXT);
		releaseSoftDropAfterTick = false;
		controller = null;
		return null;
	}

	/** True while the board is built and waiting for the first game key, or counting down. */
	public boolean isReady() {
		return readyDifficulty != null;
	}

	/** The first game key: start the 3-2-1 countdown. */
	private void beginCountdown() {
		if (readyDifficulty != null && countdown < 0) {
			countdown = COUNTDOWN_TICKS;
		}
	}

	/** Ends a running game, or cancels a board that is ready or counting down. */
	public void stop() {
		if (game != null) {
			game.stop();
		} else if (readyDifficulty != null) {
			readyDifficulty = null;
			countdown = -1;
			visuals.setIdleText("Blockfall");
		}
	}

	public void setPaused(boolean paused) {
		if (game != null) {
			game.setPaused(paused);
		}
	}

	/**
	 * A control from a Remote going down or up. Already checked by {@link RemoteControl}: the player
	 * holds a Remote linked to this base and is in range.
	 */
	public void remoteInput(ServerPlayer player, Input input, boolean pressed) {
		if (game == null) {
			if (pressed) {
				beginCountdown();
			}
			return;
		}
		controller = player.getUUID();
		if (!pressed) {
			game.release(input);
		} else if (!game.isPaused()) {
			game.press(input);
		}
	}

	/**
	 * If the player driving the board put the Remote away, walked out of range or left, let go of
	 * every held key so the shape doesn't keep sliding.
	 */
	private void checkController(ServerLevel level) {
		if (controller == null || --controllerCheckTimer > 0) {
			return;
		}
		controllerCheckTimer = CONTROLLER_CHECK_INTERVAL;
		Player player = level.getPlayerByUUID(controller);
		if (!(player instanceof ServerPlayer serverPlayer) || !RemoteControl.controls(serverPlayer, this)) {
			game.releaseAll();
			controller = null;
		}
	}

	/** A single tap of a control, as the chat commands send it. */
	public void tap(Input input) {
		if (game == null) {
			beginCountdown();
			return;
		}
		if (game.isPaused()) {
			return;
		}
		if (input == Input.SOFT_DROP) {
			// Hold soft drop for one tick, so the shape moves down one row.
			game.press(Input.SOFT_DROP);
			releaseSoftDropAfterTick = true;
		} else {
			game.press(input);
			game.release(input);
		}
	}

	// ------------------------------------------------------------------ the world

	private BoardGeometry geometry(int visibleHeight) {
		return new BoardGeometry(worldPosition, getBlockState().getValue(GameBaseBlock.FACING),
				GameSettings.WIDTH, visibleHeight, GameRules.DEFAULT.hiddenRows());
	}

	/** The board never overwrites the player's blocks: everything it needs must be air first. */
	@Nullable
	private static Component checkClear(ServerLevel level, BoardGeometry geometry) {
		for (BlockPos p : geometry.footprint()) {
			if (level.isOutsideBuildHeight(p)) {
				return Component.literal("The board doesn't fit under the height limit here.");
			}
			if (!level.getBlockState(p).isAir()) {
				return Component.literal("Something is in the way at " + p.getX() + ", " + p.getY() + ", " + p.getZ()
						+ ". The board needs a clear space " + (geometry.width() + 2) + " wide and "
						+ (geometry.totalHeight() + 1) + " tall behind the base.");
			}
		}
		return null;
	}

	private void drawFrame(ServerLevel level) {
		if (builtHeight == 0) {
			return;
		}
		BlockState frame = ModBlocks.FRAME.defaultBlockState();
		BoardGeometry geometry = geometry(builtHeight);
		int bottomY = geometry.cell(0, -1).getY();
		for (BlockPos p : geometry.frame()) {
			boolean wanted = switch (settings.frame()) {
				case FULL -> true;
				case BASE_ONLY -> p.getY() == bottomY;
				case INVISIBLE -> false;
			};
			BlockState current = level.getBlockState(p);
			if (wanted && !current.is(ModBlocks.FRAME)) {
				if (!current.isAir()) {
					level.destroyBlock(p, true);
				}
				level.setBlock(p, frame, Block.UPDATE_ALL);
			} else if (!wanted && current.is(ModBlocks.FRAME)) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	/** Sets every board square in the world to what the game's grid says. */
	private void drawPlayfield(ServerLevel level) {
		if (builtHeight == 0) {
			return;
		}
		BoardGeometry geometry = geometry(builtHeight);
		// The falling shape is drawn by display entities (BoardVisuals), not blocks.
		Board board = game != null ? game.board() : crumbleBoard;

		Set<Integer> flashing = new HashSet<>();
		if (game != null) {
			for (int row : game.clearingRows()) {
				flashing.add(row);
			}
		}

		for (int y = 0; y < geometry.totalHeight(); y++) {
			for (int x = 0; x < geometry.width(); x++) {
				BlockState wanted;
				Cell cell = board == null ? Cell.EMPTY : board.get(x, y);
				if (board != null && flashing.contains(y)) {
					wanted = ModBlocks.BOARD_CELL.withMaterial(CellMaterial.SEA_LANTERN);
				} else if (!cell.isEmpty()) {
					wanted = ModBlocks.BOARD_CELL.withMaterial(settings.theme().material(cell));
				} else {
					wanted = Blocks.AIR.defaultBlockState();
				}
				setSquare(level, geometry.cell(x, y), wanted);
			}
		}
	}

	private static void setSquare(ServerLevel level, BlockPos p, BlockState wanted) {
		BlockState current = level.getBlockState(p);
		if (current == wanted) {
			return;
		}
		if (!current.isAir() && !current.is(ModBlocks.BOARD_CELL)) {
			// Something else got into the playfield. Break it so it drops, rather than deleting it.
			level.destroyBlock(p, true);
		}
		level.setBlock(p, wanted, Block.UPDATE_ALL);
	}

	/** Removes the frame and every cell, leaving air, and forgets the board. */
	private void tearDown(ServerLevel level) {
		if (builtHeight > 0) {
			for (BlockPos p : geometry(builtHeight).footprint()) {
				BlockState current = level.getBlockState(p);
				if (current.is(ModBlocks.BOARD_CELL) || current.is(ModBlocks.FRAME)) {
					level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}
		builtHeight = 0;
		game = null;
		readyDifficulty = null;
		countdown = -1;
		crumbleBoard = null;
		visuals.removeAll();
		visuals.sweepStrays(level);
		setChanged();
	}

	// ------------------------------------------------------------------ messages

	private List<ServerPlayer> playersNearby(ServerLevel level) {
		return level.players().stream()
				.filter(p -> p.blockPosition().distSqr(worldPosition) <= (double) RANGE * RANGE)
				.toList();
	}

	private void overlayNearby(ServerLevel level, Component text) {
		for (ServerPlayer p : playersNearby(level)) {
			p.sendOverlayMessage(text);
		}
	}

	private void messageNearby(ServerLevel level, Component text) {
		for (ServerPlayer p : playersNearby(level)) {
			p.sendSystemMessage(text);
		}
	}

	// ------------------------------------------------------------------ lifecycle

	/** Breaking the base takes the whole board with it. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			tearDown(serverLevel);
		}
		super.preRemoveSideEffects(pos, state);
	}

	/** Turns the optional landing marker on or off (a setup-menu option from stage 6). */
	public void setLandingMarker(boolean on) {
		applySettings(settings.withLandingMarker(on));
	}

	public boolean hasLandingMarker() {
		return settings.landingMarker();
	}

	@Override
	public void setRemoved() {
		LoadedBases.remove(this);
		// Unloading or removed: take the display entities with us rather than leave them saved in the world.
		visuals.removeAll();
		super.setRemoved();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		output.putInt("built_height", builtHeight);
		settings.save(output);
		super.saveAdditional(output);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		builtHeight = input.getIntOr("built_height", 0);
		settings = BoardSettings.load(input);
		visuals.setTheme(settings.theme());
		visuals.setMarkerEnabled(settings.landingMarker());
	}
}
