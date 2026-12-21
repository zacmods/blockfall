package com.zacmods.blockfall.fabric;

import com.zacmods.blockfall.core.BlockfallGame;
import com.zacmods.blockfall.core.Difficulty;
import com.zacmods.blockfall.core.GameRules;
import com.zacmods.blockfall.core.GameSettings;
import com.zacmods.blockfall.core.Input;
import com.zacmods.blockfall.fabric.block.BoardCellBlock;
import com.zacmods.blockfall.fabric.block.FrameBlock;
import com.zacmods.blockfall.fabric.block.GameBaseBlock;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import com.zacmods.blockfall.fabric.game.BlockTheme;
import com.zacmods.blockfall.fabric.game.BoardGeometry;
import com.zacmods.blockfall.fabric.game.BoardOwnership;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import com.zacmods.blockfall.fabric.game.FrameStyle;
import com.zacmods.blockfall.fabric.game.BoardVisuals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * An end-to-end check that runs only when the environment variable BLOCKFALL_SMOKE_TEST is set (the
 * GitHub build does this with a real dedicated server, for Fabric and for NeoForge). It places a Game
 * Base, plays a little, and checks the world at each step, then shuts the server down. Never active in
 * normal play.
 */
public final class SmokeTest {
	private static final String PREFIX = "[Blockfall smoke test] ";
	private static final BlockPos BASE = new BlockPos(8, 200, 8);

	/** A spot no board owns, for the orphan check: inside the forced chunks, outside the footprint. */
	private static final BlockPos ORPHAN = new BlockPos(8, 240, 12);

	private static long lastScore;
	private static int tick;
	/** Ticks spent waiting for the light engine to catch up after the Light beams frame goes up. */
	private static int lightWaits;
	private static boolean finished;
	/** 1: play, check everything, then leave a game running and save. 2: check that game came back. */
	private static int phase;
	private static final java.util.List<ArmorStand> stands = new java.util.ArrayList<>();

	private SmokeTest() {
	}

	/**
	 * True if the test should run. The loader then calls {@link #onServerStarted} once the server has
	 * started, and {@link #onTick} at the end of every server tick.
	 */
	public static boolean enable() {
		String env = System.getenv("BLOCKFALL_SMOKE_TEST");
		if (env == null) {
			return false;
		}
		phase = "2".equals(env) ? 2 : 1;
		Blockfall.LOGGER.info(PREFIX + "enabled, phase " + phase);
		return true;
	}

	/**
	 * Force-loads the test chunks at startup; ticks then give them time to load fully (entities included)
	 * before placing anything, as they would be with a player standing there.
	 */
	public static void onServerStarted(MinecraftServer server) {
		for (int cx = 0; cx <= 1; cx++) {
			for (int cz = 0; cz <= 1; cz++) {
				server.overworld().setChunkForced(cx, cz, true);
			}
		}
	}

	public static void onTick(MinecraftServer server) {
		if (finished) {
			return;
		}
		tick++;
		try {
			if (phase == 2) {
				stepAfterReload(server.overworld());
			} else {
				step(server.overworld());
			}
		} catch (Throwable t) {
			fail(server, "exception at tick " + tick + ": " + t);
			Blockfall.LOGGER.error(PREFIX + "stack trace", t);
		}
	}

	private static void step(ServerLevel level) {
		MinecraftServer server = level.getServer();
		BoardGeometry geometry = new BoardGeometry(BASE, Direction.NORTH, GameSettings.WIDTH,
				Difficulty.EASY.height(), GameRules.DEFAULT.hiddenRows());
		switch (tick) {
			case 20 -> {
				level.setBlock(BASE, ModBlocks.GAME_BASE.defaultBlockState().setValue(GameBaseBlock.FACING, Direction.NORTH),
						Block.UPDATE_ALL);
				Blockfall.LOGGER.info(PREFIX + "placed Game Base at " + BASE.toShortString());
			}
			case 45 -> {
				GameBaseBlockEntity base = base(level);
				// The same path the setup menu's Start button takes.
				base.applySettings(new BoardSettings(Difficulty.EASY, FrameStyle.BASE_ONLY, BlockTheme.WOOL, true));
				Component problem = base.prepare(level);
				check(server, problem == null, "start refused: " + (problem == null ? "" : problem.getString()));
				check(server, base.isReady() && !base.isRunning(), "board should be ready, not running");
				int bottomY = geometry.cell(0, -1).getY();
				for (BlockPos p : geometry.frame()) {
					boolean isFrame = level.getBlockState(p).is(ModBlocks.FRAME);
					check(server, p.getY() == bottomY ? isFrame : level.getBlockState(p).isAir(),
							"Base only frame wrong at " + p.toShortString());
				}
				check(server, countTagged(level, BoardVisuals.DECOR_TAG) == 0,
						"Base only should have no extra parts, found " + countTagged(level, BoardVisuals.DECOR_TAG));
				pass("Easy board built with a Base-only frame (just the base), waiting for a key");
				base.applySettings(new BoardSettings(Difficulty.EASY, FrameStyle.BEAMS, BlockTheme.WOOL, true));
			}
			case 47 -> {
				// Lighting is worked out off the main thread, so give it up to 5 seconds on a busy machine.
				if (level.getBrightness(LightLayer.BLOCK, geometry.cell(0, 5)) < 13 && lightWaits < 100) {
					lightWaits++;
					tick--;
					return;
				}
				check(server, countTagged(level, BoardVisuals.DECOR_TAG) == 4,
						"expected 4 Light beam parts (core + sheath per side), found " + countTagged(level, BoardVisuals.DECOR_TAG));
				int bottomY = geometry.cell(0, -1).getY();
				for (BlockPos p : geometry.frame()) {
					FrameBlock.Look expected = p.getY() == bottomY ? FrameBlock.Look.METAL : FrameBlock.Look.LIGHT;
					check(server, level.getBlockState(p).is(ModBlocks.FRAME)
							&& level.getBlockState(p).getValue(FrameBlock.LOOK) == expected,
							"Light beams frame wrong at " + p.toShortString());
				}
				check(server, level.getBrightness(LightLayer.BLOCK, geometry.cell(0, 5)) >= 13,
						"the playfield beside a beam isn't lit");
				pass("Light beams: lit side columns, solid metal base, core and sheath displays");
				base(level).applySettings(new BoardSettings(Difficulty.EASY, FrameStyle.GLASS, BlockTheme.WOOL, true));
			}
			case 48 -> {
				check(server, countTagged(level, BoardVisuals.DECOR_TAG) == geometry.frame().size(),
						"expected a glass display on every frame block, found " + countTagged(level, BoardVisuals.DECOR_TAG));
				for (BlockPos p : geometry.frame()) {
					check(server, level.getBlockState(p).is(ModBlocks.FRAME)
							&& level.getBlockState(p).getValue(FrameBlock.LOOK) == FrameBlock.Look.HIDDEN,
							"Glass frame wrong at " + p.toShortString());
				}
				pass("Glass frame: glass on all three sides");
				base(level).applySettings(new BoardSettings(Difficulty.EASY, FrameStyle.BASE_ONLY, BlockTheme.WOOL, true));
			}
			case 50 -> {
				check(server, countTagged(level, BoardVisuals.DECOR_TAG) == 0, "Glass parts were left after switching to Base only");
				level.setBlock(ORPHAN, ModBlocks.BOARD_CELL.defaultBlockState(), Block.UPDATE_ALL);
				check(server, BoardOwnership.isOrphan(level, ORPHAN), "a lone Board Cell wasn't seen as an orphan");
				BlockPos frame = geometry.cell(0, -1);
				check(server, !BoardOwnership.isOrphan(level, frame), "the board's own frame was seen as an orphan");
				BoardOwnership.removeIfOrphan(level, ORPHAN);
				BoardOwnership.removeIfOrphan(level, frame);
				check(server, level.getBlockState(ORPHAN).isAir(), "the orphan cell wasn't removed");
				check(server, level.getBlockState(frame).is(ModBlocks.FRAME), "the frame was removed as an orphan");
				pass("orphan cells remove themselves; the board's own blocks stay");
			}
			case 70 -> {
				GameBaseBlockEntity base = base(level);
				check(server, !base.isRunning() && countDisplays(level, false) == 0,
						"shapes appeared before any key was pressed");
				check(server, countDisplays(level, true) == 1, "expected the Ready text, found "
						+ countDisplays(level, true) + " text displays");
				pass("nothing falls until a key is pressed");
				base.tap(Input.HARD_DROP); // the first key starts the countdown
			}
			case 100 -> {
				check(server, !base(level).isRunning(), "game started before the countdown finished");
				pass("counting down");
			}
			case 160 -> {
				GameBaseBlockEntity base = base(level);
				check(server, base.isRunning(), "game not running after the countdown");
				check(server, base.game().phase() == BlockfallGame.Phase.FALLING, "no shape falling at tick 120");
				check(server, countDisplays(level, false) == 12, "expected the falling shape and two waiting shapes (12 displays), found "
						+ countDisplays(level, false));
				check(server, countDisplays(level, true) == 1, "expected 1 score text, found " + countDisplays(level, true));
				pass("countdown done: falling shape, both waiting shapes and score text are showing");
				base.tap(Input.LEFT);
				base.tap(Input.ROTATE_CW);
			}
			case 158 -> {
				// Stand something in every column of the bottom row, where the shape will land.
				for (int x = 0; x < geometry.width(); x++) {
					BlockPos p = geometry.cell(x, 0);
					ArmorStand stand = new ArmorStand(level, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
					level.addFreshEntity(stand);
					stands.add(stand);
				}
			}
			case 161 -> {
				base(level).tap(Input.HARD_DROP);
			}
			case 163 -> {
				check(server, countCells(level, geometry) == 4, "expected 4 cells after hard drop, found "
						+ countCells(level, geometry));
				check(server, base(level).game().score() > 0, "hard drop scored nothing");
				for (BlockPos p : geometry.playfield()) {
					if (level.getBlockState(p).is(ModBlocks.BOARD_CELL)) {
						String material = level.getBlockState(p).getValue(BoardCellBlock.MATERIAL).getSerializedName();
						check(server, material.endsWith("_wool"), "Wool theme cell is " + material);
					}
				}
				pass("hard drop locked 4 Wool-theme cells and scored");
				for (ArmorStand stand : stands) {
					check(server, !level.getBlockState(stand.blockPosition()).is(ModBlocks.BOARD_CELL),
							"an armor stand was left inside a cell at " + stand.blockPosition().toShortString());
					stand.discard();
				}
				stands.clear();
				pass("everything standing where the shape landed was pushed out");
			}
			case 200 -> {
				base(level).tap(Input.HARD_DROP);
			}
			case 202 -> {
				check(server, countCells(level, geometry) == 8, "expected 8 cells after second drop, found "
						+ countCells(level, geometry));
				lastScore = base(level).game().score();
				base(level).stop();
			}
			case 260 -> {
				check(server, !base(level).isRunning(), "game still running after stop");
				check(server, countCells(level, geometry) == 0, "cells left after stop and crumble: "
						+ countCells(level, geometry));
				check(server, countDisplays(level, false) == 0, "shape displays left after stop: "
						+ countDisplays(level, false));
				pass("stop crumbled the stack and removed the shapes");
				check(server, base(level).highScores().best() == lastScore && lastScore > 0,
						"the stopped game (score " + lastScore + ") isn't on the high-score table: best " + base(level).highScores().best());
				pass("the finished game went on the board's high-score table");
				level.setBlock(BASE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
			case 265 -> {
				for (BlockPos p : geometry.footprint()) {
					check(server, level.getBlockState(p).isAir(), "not air after breaking base at " + p.toShortString());
				}
				check(server, countTagged(level, BoardVisuals.TAG) == 0, "display entities left after breaking base");
				pass("breaking the base removed frame, cells and displays");
			}
			case 280 -> {
				// Leave a game running for phase 2 to find after the restart.
				level.setBlock(BASE, ModBlocks.GAME_BASE.defaultBlockState().setValue(GameBaseBlock.FACING, Direction.NORTH),
						Block.UPDATE_ALL);
			}
			case 282 -> {
				GameBaseBlockEntity base = base(level);
				base.applySettings(new BoardSettings(Difficulty.EASY, FrameStyle.FULL, BlockTheme.BUILDER, false));
				Component problem = base.prepare(level);
				check(server, problem == null, "second start refused: " + (problem == null ? "" : problem.getString()));
				base.tap(Input.HARD_DROP);
			}
			case 370 -> {
				check(server, base(level).isRunning(), "second game didn't start");
				base(level).tap(Input.HARD_DROP);
			}
			case 375 -> {
				check(server, countCells(level, geometry) == 4, "expected 4 cells in the game to save, found "
						+ countCells(level, geometry));
				Blockfall.LOGGER.info(PREFIX + "leaving a game running with score " + base(level).game().score());
				Blockfall.LOGGER.info(PREFIX + "PASS phase 1");
				finish(server);
			}
			default -> {
				if (tick > 600) {
					fail(server, "timed out");
				}
			}
		}
	}

	/** Phase 2: the server was stopped mid-game and started again. */
	private static void stepAfterReload(ServerLevel level) {
		MinecraftServer server = level.getServer();
		BoardGeometry geometry = new BoardGeometry(BASE, Direction.NORTH, GameSettings.WIDTH,
				Difficulty.EASY.height(), GameRules.DEFAULT.hiddenRows());
		switch (tick) {
			case 60 -> {
				GameBaseBlockEntity base = base(level);
				check(server, base.isWaitingToResume(), "the saved game didn't come back waiting for a key");
				check(server, base.game().score() > 0, "the saved game lost its score");
				check(server, countCells(level, geometry) == 4, "expected the 4 saved cells, found "
						+ countCells(level, geometry));
				for (BlockPos p : geometry.frame()) {
					check(server, level.getBlockState(p).is(ModBlocks.FRAME), "frame missing after reload at " + p.toShortString());
				}
				pass("after a restart the game is back, paused, with its board, cells and score");
				base.tap(Input.LEFT); // any key: countdown, then carry on
			}
			case 100 -> {
				check(server, base(level).isWaitingToResume(), "resumed before the countdown finished");
			}
			case 140 -> {
				GameBaseBlockEntity base = base(level);
				check(server, !base.isWaitingToResume() && base.isRunning() && !base.game().isPaused(),
						"the game didn't carry on after the countdown");
				pass("a key and a countdown carry the saved game on");
				check(server, countDisplays(level, true) == 1, "expected 1 score text after reload, found "
						+ countDisplays(level, true));
				pass("no leftover display entities after the restart");
				base.setPaused(true); // what the Remote's Pause key does
			}
			case 141 -> {
				check(server, base(level).isWaitingToResume(), "pause didn't hold the game");
				base(level).setPaused(false);
			}
			case 170 -> {
				check(server, base(level).isWaitingToResume(), "carried on before the countdown finished");
			}
			case 210 -> {
				check(server, !base(level).isWaitingToResume() && !base(level).game().isPaused(),
						"didn't carry on after pause and countdown");
				pass("pause holds the game; continuing counts down first");
				Blockfall.LOGGER.info(PREFIX + "PASS phase 2");
				finish(server);
			}
			default -> {
				if (tick > 400) {
					fail(server, "timed out");
				}
			}
		}
	}

	private static GameBaseBlockEntity base(ServerLevel level) {
		if (level.getBlockEntity(BASE) instanceof GameBaseBlockEntity base) {
			return base;
		}
		throw new IllegalStateException("no Game Base block entity at " + BASE.toShortString());
	}

	private static int countCells(ServerLevel level, BoardGeometry geometry) {
		int n = 0;
		for (BlockPos p : geometry.playfield()) {
			if (level.getBlockState(p).is(ModBlocks.BOARD_CELL)) {
				n++;
			}
		}
		return n;
	}

	/** Score text displays, or (text false) the shapes' block displays. */
	private static int countDisplays(ServerLevel level, boolean text) {
		return text
				? level.getEntities(EntityTypes.TEXT_DISPLAY, e -> e.entityTags().contains(BoardVisuals.TAG)).size()
				: countTagged(level, BoardVisuals.SHAPE_TAG);
	}

	/** Block displays (and, for the common tag, text displays) carrying a tag. */
	private static int countTagged(ServerLevel level, String tag) {
		int n = level.getEntities(EntityTypes.BLOCK_DISPLAY, e -> e.entityTags().contains(tag)).size();
		if (tag.equals(BoardVisuals.TAG)) {
			n += level.getEntities(EntityTypes.TEXT_DISPLAY, e -> e.entityTags().contains(tag)).size();
		}
		return n;
	}

	private static void pass(String what) {
		Blockfall.LOGGER.info(PREFIX + "ok: " + what);
	}

	private static void check(MinecraftServer server, boolean condition, String message) {
		if (!condition) {
			throw new IllegalStateException(message);
		}
	}

	private static void fail(MinecraftServer server, String message) {
		Blockfall.LOGGER.error(PREFIX + "FAIL: " + message);
		finish(server);
	}

	private static void finish(MinecraftServer server) {
		finished = true;
		server.halt(false);
	}
}
