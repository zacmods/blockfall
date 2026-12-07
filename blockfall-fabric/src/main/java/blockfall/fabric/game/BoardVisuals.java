package blockfall.fabric.game;

import blockfall.core.BlockfallGame;
import blockfall.core.Board;
import blockfall.core.Cell;
import blockfall.core.GameEvent;
import blockfall.core.GameRules;
import blockfall.core.Pos;
import blockfall.core.Shape;
import blockfall.fabric.mixin.BlockDisplayAccessor;
import blockfall.fabric.mixin.DisplayAccessor;
import blockfall.fabric.mixin.TextDisplayAccessor;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Everything on a board that isn't a Board Cell block: the falling shape and the waiting shape (block
 * display entities), effects and sounds, the score text and the optional landing marker.
 *
 * <p>All of it is vanilla entities, particles and sounds sent from the server. The entities are
 * tagged with this board's position so leftovers from before a reload can be found and removed.
 */
public final class BoardVisuals {
	/** Tag on every Blockfall display entity. */
	public static final String TAG = "blockfall";
	/** How high above the board the next shape waits. */
	private static final int SKY_LIFT = 14;
	/** Ticks a display takes to glide to a new position. */
	private static final int GLIDE_TICKS = 3;
	private static final float VIEW_RANGE = 3.0f;
	private static final int MARKER_INTERVAL = 4;

	private final String boardTag;
	/** Four block displays showing one shape, and the block they show. */
	private static final class ShapeDisplays {
		final List<Display.BlockDisplay> parts = new ArrayList<>();
		BlockState look;

		void discard() {
			for (Display.BlockDisplay d : parts) {
				d.discard();
			}
			parts.clear();
			look = null;
		}
	}

	private ShapeDisplays falling = new ShapeDisplays();
	private ShapeDisplays waiting = new ShapeDisplays();
	private Shape waitingShape;
	private Display.TextDisplay scoreText;
	private String shownText = "";
	private String idleText = "Blockfall";
	/** First line while a game runs: who is playing. */
	private String gameHeader;
	/** Extra line under the score, e.g. "Paused / Press a game key" or a countdown number. */
	private String note;
	private int enteringTicks;
	private int markerTimer;
	private boolean markerEnabled;
	private BlockTheme theme = BlockTheme.BUILDER;
	private int sideMarkTimer;
	/** Cells of rows being cleared, remembered so they can burst when the rows collapse. */
	private final List<BlockPos> burstPositions = new ArrayList<>();
	private final List<BlockState> burstLooks = new ArrayList<>();

	public BoardVisuals(BlockPos basePos) {
		this.boardTag = "blockfall_" + basePos.getX() + "_" + basePos.getY() + "_" + basePos.getZ();
	}

	public void setMarkerEnabled(boolean enabled) {
		markerEnabled = enabled;
	}

	public boolean isMarkerEnabled() {
		return markerEnabled;
	}

	public void setTheme(BlockTheme theme) {
		this.theme = theme;
	}

	/** For the "Base only" frame: faint particles mark where the side walls would be. */
	public void markSideWalls(ServerLevel level, BoardGeometry geometry) {
		if (--sideMarkTimer > 0) {
			return;
		}
		sideMarkTimer = 10;
		for (int y = 0; y < geometry.visibleHeight(); y += 2) {
			for (int x : new int[] {-1, geometry.width()}) {
				BlockPos p = geometry.cell(x, y);
				level.sendParticles(ParticleTypes.WAX_OFF, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
						1, 0.2, 0.4, 0.2, 0);
			}
		}
	}

	// ------------------------------------------------------------------ events

	public void onEvent(ServerLevel level, BoardGeometry geometry, BlockfallGame game, GameEvent event) {
		switch (event) {
			case GameEvent.PieceSpawned spawned -> {
				// The waiting shape has just finished its drop: it becomes the falling shape.
				falling.discard();
				if (waitingShape == spawned.shape() && waiting.parts.size() == 4) {
					ShapeDisplays dropped = waiting;
					waiting = falling;
					falling = dropped;
					waitingShape = null;
				}
			}
			case GameEvent.PieceLocked locked -> {
				falling.discard();
				BlockPos at = geometry.cell(locked.cells().get(0).x(), locked.cells().get(0).y());
				play(level, at, SoundEvents.STONE_PLACE, locked.hardDropped() ? 1.0f : 0.6f, locked.hardDropped() ? 0.8f : 1.0f);
			}
			case GameEvent.LinesCleared cleared -> {
				Board board = game.board();
				burstPositions.clear();
				burstLooks.clear();
				for (int row : cleared.rows()) {
					for (int x = 0; x < geometry.width(); x++) {
						Cell cell = board.get(x, row);
						if (!cell.isEmpty()) {
							burstPositions.add(geometry.cell(x, row));
							burstLooks.add(theme.material(cell).vanillaLook());
						}
					}
					sparkleRow(level, geometry, row);
				}
				BlockPos mid = geometry.cell(geometry.width() / 2, cleared.rows()[0]);
				if (cleared.isQuad()) {
					play(level, mid, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
				} else {
					play(level, mid, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 0.8f + 0.15f * cleared.count());
				}
			}
			case GameEvent.RowsCollapsed collapsed -> {
				for (int i = 0; i < burstPositions.size(); i++) {
					burst(level, burstPositions.get(i), burstLooks.get(i), 10);
				}
				if (!burstPositions.isEmpty()) {
					play(level, burstPositions.get(burstPositions.size() / 2), SoundEvents.STONE_BREAK, 1.0f, 0.9f);
				}
				burstPositions.clear();
				burstLooks.clear();
			}
			case GameEvent.LevelUp up -> play(level, geometry.cell(geometry.width() / 2, geometry.visibleHeight() / 2),
					SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
			case GameEvent.GameOver over -> {
				falling.discard();
				waiting.discard();
				waitingShape = null;
				idleText = (over.reason() == GameEvent.Reason.STOPPED ? "Stopped" : "Game over")
						+ "\nScore " + over.score() + "\nLines " + over.lines() + "\nLevel " + over.level();
				play(level, geometry.cell(geometry.width() / 2, 0),
						over.reason() == GameEvent.Reason.STOPPED ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.ANVIL_LAND,
						0.8f, 0.8f);
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ every tick

	/** Moves the shapes to where the game says they are. {@code game} is null when no game is running. */
	public void update(ServerLevel level, BoardGeometry geometry, BlockfallGame game) {
		if (game == null || game.isOver()) {
			falling.discard();
			waiting.discard();
			waitingShape = null;
			updateText(level, geometry, idleText);
			return;
		}

		// The falling shape.
		game.currentPiece().ifPresentOrElse(piece -> {
			ensureShape(level, falling, piece.shape(), piece.cells(), geometry, 0);
			moveTo(falling, piece.cells(), geometry, 0);
		}, falling::discard);

		// The waiting shape: up in the sky, then dropping in while the game waits to bring it in.
		Shape next = game.nextShapes().isEmpty() ? null : game.nextShapes().get(0);
		if (next == null) {
			waiting.discard();
			waitingShape = null;
		} else {
			List<Pos> landing = game.spawnPosition(next).cells();
			int lift = skyLift(level, geometry, landing);
			double offset;
			if (game.phase() == BlockfallGame.Phase.ENTERING) {
				enteringTicks++;
				double p = Math.min(1.0, (double) enteringTicks / Math.max(1, GameRules.DEFAULT.entryDelay()));
				offset = lift * (1.0 - p * p); // speeds up as it falls
			} else {
				enteringTicks = 0;
				offset = lift;
			}
			if (waitingShape != next || waiting.parts.size() != 4) {
				waiting.discard();
				ensureShape(level, waiting, next, landing, geometry, offset);
				waitingShape = next;
				BlockPos top = geometry.cell(geometry.width() / 2, landing.get(0).y());
				level.sendParticles(ParticleTypes.POOF, top.getX() + 0.5, top.getY() + offset + 0.5, top.getZ() + 0.5,
						12, 1.0, 0.5, 1.0, 0.02);
			}
			moveTo(waiting, landing, geometry, offset);
		}

		updateText(level, geometry, (gameHeader != null && !gameHeader.equals("?") ? gameHeader + "\n" : "")
				+ "Score " + game.score() + "\nLines " + game.lines() + "\nLevel " + game.level()
				+ (note != null ? "\n\n" + note : game.isPaused() ? "\n(paused)" : ""));

		if (markerEnabled && game.phase() == BlockfallGame.Phase.FALLING && --markerTimer <= 0) {
			markerTimer = MARKER_INTERVAL;
			showLandingMarker(level, geometry, game.landingCells());
		}
	}

	public void setGameHeader(String header) {
		this.gameHeader = header;
	}

	/** A new high score: a burst of totem sparkles and fireworks over the board, and a fanfare. */
	public void celebrate(ServerLevel level, BoardGeometry geometry) {
		BlockPos top = geometry.cell(geometry.width() / 2, geometry.visibleHeight());
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, top.getX() + 0.5, top.getY() + 1.0, top.getZ() + 0.5,
				120, 2.5, 2.0, 2.5, 0.4);
		level.sendParticles(ParticleTypes.FIREWORK, top.getX() + 0.5, top.getY() + 3.0, top.getZ() + 0.5,
				80, 3.0, 1.5, 3.0, 0.15);
		play(level, top, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2.0f, 1.0f);
	}

	public void setNote(String note) {
		this.note = note;
	}

	/** The idle text shown on a board with no game, e.g. after building it. */
	public void setIdleText(String text) {
		idleText = text;
	}

	// ------------------------------------------------------------------ cleanup

	/** Removes every entity this board made. */
	public void removeAll() {
		falling.discard();
		waiting.discard();
		waitingShape = null;
		if (scoreText != null) {
			scoreText.discard();
			scoreText = null;
		}
		shownText = "";
	}

	/** Removes Blockfall entities for this board that this object doesn't own, e.g. left over from a reload. */
	public void sweepStrays(ServerLevel level) {
		// If the score text went missing from the world without being removed, forget it so it's remade.
		if (scoreText != null && level.getEntity(scoreText.getUUID()) == null) {
			scoreText = null;
			shownText = "";
		}
		Set<Entity> owned = new HashSet<>(falling.parts);
		owned.addAll(waiting.parts);
		if (scoreText != null) {
			owned.add(scoreText);
		}
		List<Entity> strays = new ArrayList<>();
		level.getEntities(EntityTypes.BLOCK_DISPLAY, e -> e.entityTags().contains(boardTag) && !owned.contains(e), strays);
		level.getEntities(EntityTypes.TEXT_DISPLAY, e -> e.entityTags().contains(boardTag) && !owned.contains(e), strays);
		for (Entity e : strays) {
			e.discard();
		}
	}

	/** Bursts a board square that is being taken away (used by the game-over crumble). */
	public void crumble(ServerLevel level, BlockPos pos, Cell cell) {
		burst(level, pos, theme.material(cell).vanillaLook(), 6);
	}

	/** A note for each countdown number, and a higher one for "go". */
	public void countdownSound(ServerLevel level, BoardGeometry geometry, boolean go) {
		BlockPos at = geometry.cell(geometry.width() / 2, geometry.visibleHeight() / 2);
		level.playSound(null, at, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 1.5f, go ? 2.0f : 1.0f);
	}

	public void crumbleSound(ServerLevel level, BlockPos pos) {
		play(level, pos, SoundEvents.DEEPSLATE_BREAK, 0.8f, 1.0f);
	}

	// ------------------------------------------------------------------ helpers

	private void ensureShape(ServerLevel level, ShapeDisplays displays, Shape shape, List<Pos> cells,
			BoardGeometry geometry, double yOffset) {
		BlockState look = theme.material(shape.cell()).vanillaLook();
		boolean ok = displays.look == look && displays.parts.size() == cells.size()
				&& displays.parts.stream().noneMatch(Entity::isRemoved);
		if (ok) {
			return;
		}
		displays.discard();
		for (Pos c : cells) {
			BlockPos p = geometry.cell(c.x(), c.y());
			displays.parts.add(spawnBlock(level, look, p.getX(), p.getY() + yOffset, p.getZ()));
		}
		displays.look = look;
	}

	private static void moveTo(ShapeDisplays shape, List<Pos> cells, BoardGeometry geometry, double yOffset) {
		List<Display.BlockDisplay> displays = shape.parts;
		for (int i = 0; i < displays.size() && i < cells.size(); i++) {
			BlockPos p = geometry.cell(cells.get(i).x(), cells.get(i).y());
			Display.BlockDisplay d = displays.get(i);
			double x = p.getX();
			double y = p.getY() + yOffset;
			double z = p.getZ();
			if (d.getX() != x || d.getY() != y || d.getZ() != z) {
				d.setPos(x, y, z);
			}
		}
	}

	private Display.BlockDisplay spawnBlock(ServerLevel level, BlockState look, double x, double y, double z) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).blockfall$setBlockState(look);
		((DisplayAccessor) d).blockfall$setPosRotInterpolationDuration(GLIDE_TICKS);
		((DisplayAccessor) d).blockfall$setViewRange(VIEW_RANGE);
		d.setPos(x, y, z);
		d.addTag(TAG);
		d.addTag(boardTag);
		level.addFreshEntity(d);
		return d;
	}

	/** Score text beside the frame, on the player's right, always turned to face the viewer. */
	private void updateText(ServerLevel level, BoardGeometry geometry, String text) {
		if (scoreText == null || scoreText.isRemoved()) {
			BlockPos p = geometry.cell(geometry.width() + 2, geometry.visibleHeight() - 4);
			Display.TextDisplay d = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
			DisplayAccessor display = (DisplayAccessor) d;
			display.blockfall$setBillboardConstraints(Display.BillboardConstraints.CENTER);
			display.blockfall$setViewRange(VIEW_RANGE);
			display.blockfall$setTransformation(new Transformation(
					new Vector3f(), new Quaternionf(), new Vector3f(2.5f, 2.5f, 2.5f), new Quaternionf()));
			((TextDisplayAccessor) d).blockfall$setLineWidth(200);
			((TextDisplayAccessor) d).blockfall$setBackgroundColor(0x80000000);
			d.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
			d.addTag(TAG);
			d.addTag(boardTag);
			level.addFreshEntity(d);
			scoreText = d;
			shownText = "";
		}
		if (!text.equals(shownText)) {
			((TextDisplayAccessor) scoreText).blockfall$setText(Component.literal(text));
			shownText = text;
		}
	}

	/** Never lets the waiting shape go above the world's height limit. */
	private static int skyLift(ServerLevel level, BoardGeometry geometry, List<Pos> cells) {
		int top = Integer.MIN_VALUE;
		for (Pos c : cells) {
			top = Math.max(top, geometry.cell(c.x(), c.y()).getY());
		}
		return Math.max(0, Math.min(SKY_LIFT, level.getMaxY() - 1 - top));
	}

	private static void sparkleRow(ServerLevel level, BoardGeometry geometry, int row) {
		BlockPos left = geometry.cell(0, row);
		BlockPos right = geometry.cell(geometry.width() - 1, row);
		double cx = (left.getX() + right.getX()) / 2.0 + 0.5;
		double cz = (left.getZ() + right.getZ()) / 2.0 + 0.5;
		boolean alongX = geometry.facing().getClockWise().getAxis() == Direction.Axis.X;
		level.sendParticles(ParticleTypes.END_ROD, cx, left.getY() + 0.5, cz, 24,
				alongX ? 2.5 : 0.3, 0.3, alongX ? 0.3 : 2.5, 0.02);
	}

	private static void burst(ServerLevel level, BlockPos pos, BlockState look, int count) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, look),
				pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count, 0.3, 0.3, 0.3, 0.1);
	}

	private static void showLandingMarker(ServerLevel level, BoardGeometry geometry, List<Pos> cells) {
		Direction right = geometry.facing().getClockWise();
		for (Pos c : cells) {
			BlockPos p = geometry.cell(c.x(), c.y());
			double cx = p.getX() + 0.5;
			double cy = p.getY() + 0.5;
			double cz = p.getZ() + 0.5;
			for (int sx = -1; sx <= 1; sx += 2) {
				for (int sy = -1; sy <= 1; sy += 2) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
							cx + 0.5 * sx * right.getStepX(), cy + 0.5 * sy, cz + 0.5 * sx * right.getStepZ(),
							1, 0, 0, 0, 0);
				}
			}
		}
	}

	private static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
	}
}
