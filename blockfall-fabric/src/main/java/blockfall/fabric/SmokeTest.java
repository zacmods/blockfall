package blockfall.fabric;

import blockfall.core.BlockfallGame;
import blockfall.core.Difficulty;
import blockfall.core.GameRules;
import blockfall.core.GameSettings;
import blockfall.core.Input;
import blockfall.fabric.block.BoardCellBlock;
import blockfall.fabric.block.GameBaseBlock;
import blockfall.fabric.block.ModBlocks;
import blockfall.fabric.block.entity.GameBaseBlockEntity;
import blockfall.fabric.game.BlockTheme;
import blockfall.fabric.game.BoardGeometry;
import blockfall.fabric.game.BoardSettings;
import blockfall.fabric.game.FrameStyle;
import blockfall.fabric.game.BoardVisuals;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * An end-to-end check that runs only when the environment variable BLOCKFALL_SMOKE_TEST is set (the
 * GitHub build does this with a real dedicated server). It places a Game Base, plays a little, and
 * checks the world at each step, then shuts the server down. Never active in normal play.
 */
public final class SmokeTest {
	private static final String PREFIX = "[Blockfall smoke test] ";
	private static final BlockPos BASE = new BlockPos(8, 200, 8);

	private static int tick;
	private static boolean finished;

	private SmokeTest() {
	}

	public static void registerIfEnabled() {
		if (System.getenv("BLOCKFALL_SMOKE_TEST") == null) {
			return;
		}
		Blockfall.LOGGER.info(PREFIX + "enabled");
		// Force-load the test chunk at startup, then give it time to load fully (entities included)
		// before placing anything, as it would be with a player standing there.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> server.overworld().setChunkForced(0, 0, true));
		ServerTickEvents.END_SERVER_TICK.register(SmokeTest::onTick);
	}

	private static void onTick(MinecraftServer server) {
		if (finished) {
			return;
		}
		tick++;
		try {
			step(server.overworld());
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
				pass("Easy board built with a Base-only frame, waiting for a key");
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
				check(server, countDisplays(level, false) >= 8, "expected falling + waiting shape displays, found "
						+ countDisplays(level, false));
				check(server, countDisplays(level, true) == 1, "expected 1 score text, found " + countDisplays(level, true));
				pass("countdown done: falling shape, waiting shape and score text are showing");
				base.tap(Input.LEFT);
				base.tap(Input.ROTATE_CW);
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
			}
			case 200 -> {
				base(level).tap(Input.HARD_DROP);
			}
			case 202 -> {
				check(server, countCells(level, geometry) == 8, "expected 8 cells after second drop, found "
						+ countCells(level, geometry));
				base(level).stop();
			}
			case 260 -> {
				check(server, !base(level).isRunning(), "game still running after stop");
				check(server, countCells(level, geometry) == 0, "cells left after stop and crumble: "
						+ countCells(level, geometry));
				check(server, countDisplays(level, false) == 0, "shape displays left after stop: "
						+ countDisplays(level, false));
				pass("stop crumbled the stack and removed the shapes");
				level.setBlock(BASE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
			case 265 -> {
				for (BlockPos p : geometry.footprint()) {
					check(server, level.getBlockState(p).isAir(), "not air after breaking base at " + p.toShortString());
				}
				check(server, countDisplays(level, false) + countDisplays(level, true) == 0,
						"display entities left after breaking base");
				pass("breaking the base removed frame, cells and displays");
				Blockfall.LOGGER.info(PREFIX + "PASS");
				finish(server);
			}
			default -> {
				if (tick > 600) {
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

	private static int countDisplays(ServerLevel level, boolean text) {
		return text
				? level.getEntities(EntityTypes.TEXT_DISPLAY, e -> e.entityTags().contains(BoardVisuals.TAG)).size()
				: level.getEntities(EntityTypes.BLOCK_DISPLAY, e -> e.entityTags().contains(BoardVisuals.TAG)).size();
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
