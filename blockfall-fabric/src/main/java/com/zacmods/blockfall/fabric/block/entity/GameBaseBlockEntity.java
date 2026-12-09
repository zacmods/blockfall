package com.zacmods.blockfall.fabric.block.entity;

import com.zacmods.blockfall.fabric.network.Popups;
import com.zacmods.blockfall.core.BlockfallGame;
import com.zacmods.blockfall.core.Board;
import com.zacmods.blockfall.core.Cell;
import com.zacmods.blockfall.core.Difficulty;
import com.zacmods.blockfall.core.GameEvent;
import com.zacmods.blockfall.core.GameRules;
import com.zacmods.blockfall.core.GameSettings;
import com.zacmods.blockfall.core.Input;
import com.zacmods.blockfall.core.Rewards;
import com.zacmods.blockfall.core.HighScores;
import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.block.BoardCellBlock;
import com.zacmods.blockfall.fabric.block.CellMaterial;
import com.zacmods.blockfall.fabric.block.FrameBlock;
import com.zacmods.blockfall.fabric.block.GameBaseBlock;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.game.BoardGeometry;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import com.zacmods.blockfall.fabric.game.FrameStyle;
import com.zacmods.blockfall.fabric.game.BoardVisuals;
import com.zacmods.blockfall.fabric.game.LoadedBases;
import com.zacmods.blockfall.fabric.network.RemoteControl;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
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
	private static final String RESUME_NOTE = "Paused\nAny game key: continue\nSneak + Pause: stop";
	/** This board's best games. Saved. */
	private HighScores highScores = new HighScores();
	/** Who is playing the current game (the player whose key started it), for rewards and the high-score table. */
	@Nullable
	private UUID playerId;
	private String playerName = "?";
	/** Quads in the current game, for rewards. */
	private int quads;
	/** Set while a game is held (after a reload, or when its area unloaded), waiting for a key to carry on. */
	private boolean resumePending;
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
		}
		if (--straySweepTimer <= 0) {
			// Display entities saved with the chunk before a reload; they load a little after the base.
			straySweepTimer = STRAY_SWEEP_INTERVAL;
			visuals.sweepStrays(level);
		}
		if (builtHeight == 0) {
			return;
		}
		if (!boardLoaded(level)) {
			// Part of the board's area isn't loaded (it can span two chunks). Touch nothing, and hold
			// the game until the player comes back and presses a key.
			if (game != null && !game.isOver() && !resumePending) {
				holdForResume();
			}
			countdown = -1;
			return;
		}
		BoardGeometry geometry = geometry(builtHeight);
		if (--frameCheckTimer <= 0) {
			frameCheckTimer = FRAME_CHECK_INTERVAL;
			drawFrame(level);
		}
		tickCountdown(level);

		if (game == null) {
			tickCrumble(level);
			drawPlayfield(level);
			visuals.update(level, geometry, null);
			return;
		}

		checkController(level);
		game.tick();
		if (releaseSoftDropAfterTick) {
			game.release(Input.SOFT_DROP);
			releaseSoftDropAfterTick = false;
		}

		boolean over = false;
		for (GameEvent event : game.drainEvents()) {
			visuals.onEvent(level, geometry, game, event);
			over |= handleEvent(level, event);
		}

		if (over) {
			crumbleBoard = game.board();
			crumbleTimer = 0;
			game = null;
			resumePending = false;
		}

		drawPlayfield(level);
		visuals.update(level, geometry, game);
		// The game changes every tick: make sure the newest state is what gets saved with the chunk.
		setChanged();
	}

	/** True when every chunk the board, its sky and its score text use is loaded. */
	private boolean boardLoaded(ServerLevel level) {
		BoardGeometry g = geometry(builtHeight);
		return level.isLoaded(g.cell(-1, -1)) && level.isLoaded(g.cell(g.width() + 2, -1));
	}

	/** Pauses the game until the next game key, which starts a countdown and then carries on. */
	private void holdForResume() {
		if (game != null) {
			game.setPaused(true);
			game.releaseAll();
		}
		resumePending = true;
		countdown = -1;
		visuals.setNote(RESUME_NOTE);
		controller = null;
	}

	/**
	 * 3, 2, 1, go: a second each, shown on the score text and the action bar, with a note each second.
	 * Used both to start a new game and to carry on with a held (e.g. reloaded) one.
	 */
	private void tickCountdown(ServerLevel level) {
		if (countdown < 0) {
			return;
		}
		BoardGeometry geometry = geometry(builtHeight);
		if (countdown % 20 == 0 && countdown > 0) {
			String number = String.valueOf(countdown / 20);
			if (game == null) {
				visuals.setIdleText(number);
			} else {
				visuals.setNote(number);
			}
			for (ServerPlayer p : playersNearby(level)) {
				Popups.countdown(p, number, false);
			}
			visuals.countdownSound(level, geometry, false);
		}
		if (countdown == 0) {
			countdown = -1;
			for (ServerPlayer p : playersNearby(level)) {
				Popups.countdown(p, "Go!", true);
			}
			visuals.countdownSound(level, geometry, true);
			if (game != null && resumePending) {
				resumePending = false;
				visuals.setNote(null);
				game.setPaused(false);
			} else if (readyDifficulty != null) {
				Difficulty difficulty = readyDifficulty;
				readyDifficulty = null;
				game = BlockfallGame.create(difficulty, level.getRandom().nextLong());
				game.start();
				quads = 0;
				visuals.setGameHeader(playerName);
				messageNearby(level, Component.literal(playerName + " started a game of Blockfall ("
						+ BoardSettings.difficultyLabel(difficulty) + ")."));
			}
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
				if (cleared.isQuad()) {
					quads++;
				}
				String text = cleared.isQuad()
						? "Quad! +" + cleared.points()
						: cleared.count() + (cleared.count() == 1 ? " line" : " lines") + " +" + cleared.points();
				popupNearby(level, text);
			}
			case GameEvent.LevelUp up -> popupNearby(level, "Level " + up.level());
			case GameEvent.GameOver over -> {
				String what = over.reason() == GameEvent.Reason.STOPPED ? "stopped" : "game over";
				messageNearby(level, Component.literal("Blockfall " + what + ": " + playerName + " scored " + over.score()
						+ " (" + over.lines() + " lines, level " + over.level() + ")."));
				finishGame(level, over);
				return true;
			}
			default -> {
			}
		}
		return false;
	}

	/** High score table and rewards for a game that just ended. */
	private void finishGame(ServerLevel level, GameEvent.GameOver over) {
		int place = highScores.submit(new HighScores.Entry(playerName, over.score(), over.lines(), builtDifficulty()));
		if (place == 1) {
			messageNearby(level, Component.literal("New Blockfall high score on this board: " + playerName + ", " + over.score() + "!"));
			visuals.celebrate(level, geometry(builtHeight));
		} else if (place > 1) {
			messageNearby(level, Component.literal(playerName + " made #" + place + " on this board's high scores."));
		}
		visuals.setIdleText((over.reason() == GameEvent.Reason.STOPPED ? "Stopped" : "Game over")
				+ "\n" + playerName + "  " + over.score() + "\nLines " + over.lines() + "   Level " + over.level()
				+ highScoreText());

		Rewards rewards = Rewards.forGame(over.lines(), quads);
		Player player = playerId == null ? null : level.getPlayerByUUID(playerId);
		if (!rewards.isEmpty() && player instanceof ServerPlayer winner
				&& winner.blockPosition().distSqr(worldPosition) <= (double) RANGE * RANGE) {
			winner.giveExperiencePoints(rewards.experience());
			if (rewards.emeralds() > 0) {
				ItemStack emeralds = new ItemStack(Items.EMERALD, rewards.emeralds());
				if (!winner.getInventory().add(emeralds) && !emeralds.isEmpty()) {
					// Inventory full: drop what's left at the player's feet.
					level.addFreshEntity(new ItemEntity(level, winner.getX(), winner.getY(), winner.getZ(), emeralds));
				}
			}
			winner.sendSystemMessage(Component.literal("Blockfall rewards: " + rewards.experience() + " experience"
					+ (rewards.emeralds() > 0 ? " and " + rewards.emeralds() + (rewards.emeralds() == 1 ? " emerald" : " emeralds") : "")
					+ "."));
		}
		setChanged();
	}

	/** The high-score table as display lines, starting with a blank line; empty if there are none. */
	private String highScoreText() {
		if (highScores.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder("\n\nHigh scores");
		int i = 1;
		for (HighScores.Entry e : highScores.entries()) {
			b.append("\n").append(i++).append(". ").append(e.player()).append("  ").append(e.score());
		}
		return b.toString();
	}

	private Difficulty builtDifficulty() {
		for (Difficulty d : Difficulty.values()) {
			if (d.height() == builtHeight) {
				return d;
			}
		}
		return settings.difficulty();
	}

	public HighScores highScores() {
		return highScores;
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
		visuals.setIdleText(READY_TEXT + highScoreText());
		releaseSoftDropAfterTick = false;
		controller = null;
		return null;
	}

	/** True while the board is built and waiting for the first game key, or counting down. */
	public boolean isReady() {
		return readyDifficulty != null;
	}

	/** True while a game is held, waiting for a key to carry on (e.g. after a reload). */
	public boolean isWaitingToResume() {
		return game != null && resumePending;
	}

	/** True if this base's board (frame, playfield or entry rows) uses that position. */
	public boolean owns(BlockPos pos) {
		return builtHeight > 0 && geometry(builtHeight).footprint().contains(pos);
	}

	/** The first game key: start the 3-2-1 countdown. */
	/** {@code starter} is who pressed the key; they become the player of a new game. */
	private void beginCountdown(@Nullable ServerPlayer starter) {
		if (countdown >= 0) {
			return;
		}
		if (readyDifficulty != null) {
			playerId = starter == null ? null : starter.getUUID();
			playerName = starter == null ? "?" : starter.getName().getString();
			countdown = COUNTDOWN_TICKS;
		} else if (game != null && resumePending) {
			if (playerId == null && starter != null) {
				playerId = starter.getUUID();
				playerName = starter.getName().getString();
			}
			countdown = COUNTDOWN_TICKS;
		}
	}

	/** Ends a running game, or cancels a board that is ready or counting down. */
	public void stop() {
		if (game != null) {
			game.stop();
			resumePending = false;
			countdown = -1;
			visuals.setNote(null);
		} else if (readyDifficulty != null) {
			readyDifficulty = null;
			countdown = -1;
			visuals.setIdleText("Blockfall");
		}
	}

	/** Pause holds the game until a key (or resume); resume carries on after the countdown. */
	public void setPaused(boolean paused) {
		if (game == null || game.isOver()) {
			return;
		}
		if (paused) {
			if (!resumePending) {
				holdForResume();
			}
		} else if (resumePending) {
			beginCountdown(null);
		}
	}

	/**
	 * The Remote's Pause key, from wherever the player is: pauses the game; pressed again (or any
	 * game key) it carries on after the 3-2-1 countdown, so there's time to get back into position.
	 */
	public void remotePause(ServerPlayer player) {
		if (game == null || game.isOver()) {
			Popups.info(player, Component.literal(isReady() ? "Press a game key to start." : "No game running."));
			return;
		}
		if (resumePending) {
			beginCountdown(player);
		} else {
			holdForResume();
			Popups.info(player, Component.literal("Paused. Pause or any game key: continue. Sneak + Pause: stop."));
		}
	}

	/** Sneak + the Remote's Pause key: stops a paused game, or cancels a board waiting to start. */
	public void remoteStop(ServerPlayer player) {
		if (game != null && !game.isOver() && !resumePending) {
			Popups.info(player, Component.literal("Pause first, then Sneak + Pause to stop."));
		} else if (game != null || isReady()) {
			stop();
			Popups.info(player, Component.literal("Stopped."));
		}
	}

	/**
	 * A control from a Remote going down or up. Already checked by {@link RemoteControl}: the player
	 * holds a Remote linked to this base and is in range.
	 */
	public void remoteInput(ServerPlayer player, Input input, boolean pressed) {
		if (game == null || resumePending) {
			if (pressed) {
				beginCountdown(player);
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
		tap(input, null);
	}

	/** A single tap from a command; {@code player} is who typed it, if anyone. */
	public void tap(Input input, @Nullable ServerPlayer player) {
		if (game == null || resumePending) {
			beginCountdown(player);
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
		FrameStyle style = settings.frame();
		BoardGeometry geometry = geometry(builtHeight);
		int bottomY = geometry.cell(0, -1).getY();
		for (BlockPos p : geometry.frame()) {
			FrameBlock.Look look = style.lookAt(p.getY() == bottomY);
			BlockState frame = look == null ? null : ModBlocks.FRAME.defaultBlockState().setValue(FrameBlock.LOOK, look);
			boolean wanted = frame != null;
			BlockState current = level.getBlockState(p);
			if (wanted && current != frame) {
				if (!current.isAir() && !current.is(ModBlocks.FRAME)) {
					level.destroyBlock(p, true);
				}
				level.setBlock(p, frame, Block.UPDATE_ALL);
			} else if (!wanted && current.is(ModBlocks.FRAME)) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		visuals.updateFrameDecor(level, geometry, style);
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
				setSquare(level, geometry.cell(x, y), wanted, geometry.facing().getOpposite());
			}
		}
	}

	private static void setSquare(ServerLevel level, BlockPos p, BlockState wanted, Direction front) {
		BlockState current = level.getBlockState(p);
		if (current == wanted) {
			return;
		}
		if (!wanted.isAir()) {
			pushOut(level, p, front);
		}
		if (!current.isAir() && !current.is(ModBlocks.BOARD_CELL)) {
			// Something else got into the playfield. Break it so it drops, rather than deleting it.
			level.destroyBlock(p, true);
		}
		level.setBlock(p, wanted, Block.UPDATE_ALL);
	}

	/**
	 * Moves anyone standing where a cell is about to appear to the front of the board (the side the
	 * player faces it from), climbing a block or two if that spot is taken, so nobody gets stuck inside.
	 */
	private static void pushOut(ServerLevel level, BlockPos p, Direction front) {
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(p))) {
			BlockPos out = p.relative(front);
			for (int up = 0; up < 3 && !level.getBlockState(out).isAir(); up++) {
				out = out.above();
			}
			entity.teleportTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5);
		}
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
		resumePending = false;
		readyDifficulty = null;
		countdown = -1;
		crumbleBoard = null;
		visuals.setNote(null);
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

	private void popupNearby(ServerLevel level, String text) {
		for (ServerPlayer p : playersNearby(level)) {
			Popups.popup(p, text);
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
		if (game != null && !game.isOver()) {
			output.putString("game", game.save());
		}
		output.putBoolean("ready", readyDifficulty != null);
		output.putString("high_scores", highScores.save());
		if (game != null && !game.isOver()) {
			output.putString("player_name", playerName);
			if (playerId != null) {
				output.putString("player_id", playerId.toString());
			}
			output.putInt("quads", quads);
		}
		super.saveAdditional(output);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		builtHeight = input.getIntOr("built_height", 0);
		settings = BoardSettings.load(input);
		visuals.setTheme(settings.theme());
		visuals.setMarkerEnabled(settings.landingMarker());
		game = null;
		resumePending = false;
		readyDifficulty = null;
		highScores = HighScores.load(input.getStringOr("high_scores", ""));
		playerName = input.getStringOr("player_name", "?");
		quads = input.getIntOr("quads", 0);
		try {
			String id = input.getStringOr("player_id", "");
			playerId = id.isEmpty() ? null : UUID.fromString(id);
		} catch (IllegalArgumentException e) {
			playerId = null;
		}
		visuals.setGameHeader(playerName);
		String saved = input.getStringOr("game", "");
		if (!saved.isEmpty() && builtHeight > 0) {
			try {
				game = BlockfallGame.load(saved);
				holdForResume();
			} catch (IllegalArgumentException e) {
				Blockfall.LOGGER.warn("Couldn't load the Blockfall game at {}: {}", worldPosition.toShortString(), e.getMessage());
				game = null;
			}
		} else if (input.getBooleanOr("ready", false) && builtHeight > 0) {
			readyDifficulty = settings.difficulty();
			visuals.setIdleText(READY_TEXT + highScoreText());
		} else if (builtHeight > 0) {
			visuals.setIdleText("Blockfall" + highScoreText());
		}
	}
}
