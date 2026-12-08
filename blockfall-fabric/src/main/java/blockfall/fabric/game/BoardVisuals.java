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
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Everything on a board that isn't a Board Cell or Frame block: the falling shape and the two waiting
 * shapes (block display entities), the frame parts of the Glass, Light beams and Base only styles,
 * the landing marker sparks, effects and sounds, and the score text.
 *
 * <p>All of it is vanilla entities, particles and sounds sent from the server. Every entity is tagged
 * with this board's position (and its kind), so leftovers from before a reload can be found and removed.
 */
public final class BoardVisuals {
	/** Tag on every Blockfall display entity. */
	public static final String TAG = "blockfall";
	/** Extra tags by kind, so each kind can be counted or cleared on its own. */
	public static final String SHAPE_TAG = "blockfall_shape";
	public static final String DECOR_TAG = "blockfall_decor";

	/**
	 * How far above its entering spot each waiting shape sits: the next one just above the top of the
	 * board, the one after it high in the sky. When a shape enters, each moves down one place.
	 */
	private static final int[] WAIT_LIFTS = {3, 14};
	/** Ticks a display takes to glide to a new position. */
	private static final int GLIDE_TICKS = 3;
	private static final float VIEW_RANGE = 3.0f;
	/** Width of the Base only edge lines, in blocks. */
	private static final float EDGE_LINE = 0.14f;
	/** Width of the Light beams' glass sheath and their bright core, in blocks. */
	private static final float BEAM = 0.84f;
	private static final float BEAM_CORE = 0.34f;
	/** Ticks between bursts of landing-marker sparks. */
	private static final int MARKER_INTERVAL = 3;
	/** Sparks along each outside edge of a landing cell. */
	private static final int SPARKS_PER_EDGE = 4;

	/** Some block displays showing one thing, and the block they show. */
	private static final class Displays {
		final List<Display.BlockDisplay> parts = new ArrayList<>();
		BlockState look;
		/** What these displays were built for, to know when to rebuild them. */
		String key = "";

		void discard() {
			for (Display.BlockDisplay d : parts) {
				d.discard();
			}
			parts.clear();
			look = null;
			key = "";
		}

		boolean intact() {
			return parts.stream().noneMatch(Entity::isRemoved);
		}
	}

	private final String boardTag;
	private Displays falling = new Displays();
	/** The waiting shapes, next first, and which shape each shows. */
	private final Displays[] waiting = {new Displays(), new Displays()};
	private final Shape[] waitingShapes = new Shape[WAIT_LIFTS.length];
	private final Displays frameDecor = new Displays();
	private Display.TextDisplay scoreText;
	private String shownText = "";
	private String idleText = "Blockfall";
	/** First line while a game runs: who is playing. */
	private String gameHeader;
	/** Extra line under the score, e.g. "Paused / Press a game key" or a countdown number. */
	private String note;
	private int enteringTicks;
	private boolean markerEnabled;
	private int markerTimer;
	private BlockTheme theme = BlockTheme.BUILDER;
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

	public void setGameHeader(String header) {
		this.gameHeader = header;
	}

	public void setNote(String note) {
		this.note = note;
	}

	/** The idle text shown on a board with no game, e.g. after building it. */
	public void setIdleText(String text) {
		idleText = text;
	}

	// ------------------------------------------------------------------ frame decorations

	/**
	 * Draws the display-entity parts of a frame style. Glass: a glass block over each (invisible)
	 * Frame block. Light beams: in each side column a bright white core inside a light-blue glass
	 * sheath, both always fully lit; the Frame blocks inside give off real light. Base only: a thin
	 * glowing line down each side edge. Rebuilt only when the style or board changes, or a part went missing.
	 */
	public void updateFrameDecor(ServerLevel level, BoardGeometry geometry, FrameStyle style) {
		String key = style + "/" + geometry.visibleHeight() + "/" + geometry.facing() + "/" + geometry.base();
		if (key.equals(frameDecor.key) && frameDecor.intact()) {
			return;
		}
		frameDecor.discard();
		Direction right = geometry.facing().getClockWise();
		boolean alongX = right.getAxis() == Direction.Axis.X;
		float height = geometry.visibleHeight();
		switch (style) {
			case GLASS -> {
				BlockState glass = Blocks.GLASS.defaultBlockState();
				for (BlockPos p : geometry.frame()) {
					frameDecor.parts.add(spawnShaped(level, glass, p, new Vector3f(), new Vector3f(1, 1, 1), DECOR_TAG, false));
				}
			}
			case BEAMS -> {
				BlockState sheath = Blocks.STAINED_GLASS.lightBlue().defaultBlockState();
				BlockState core = Blocks.CONCRETE.white().defaultBlockState();
				float pad = (1 - BEAM) / 2;
				float corePad = (1 - BEAM_CORE) / 2;
				for (int x : new int[] {-1, geometry.width()}) {
					BlockPos p = geometry.cell(x, 0);
					frameDecor.parts.add(spawnShaped(level, core, p, new Vector3f(corePad, 0, corePad),
							new Vector3f(BEAM_CORE, height, BEAM_CORE), DECOR_TAG, true));
					frameDecor.parts.add(spawnShaped(level, sheath, p, new Vector3f(pad, 0, pad),
							new Vector3f(BEAM, height, BEAM), DECOR_TAG, true));
				}
			}
			case BASE_ONLY -> {
				BlockState white = Blocks.CONCRETE.white().defaultBlockState();
				float depth = (1 - EDGE_LINE) / 2;
				for (int x : new int[] {-1, geometry.width()}) {
					// Hug the face of the side column that touches the playfield, so the line is the edge.
					boolean towardRight = x == -1;
					boolean positive = (right.getStepX() + right.getStepZ()) > 0;
					float along = towardRight == positive ? 1 - EDGE_LINE : 0;
					BlockPos p = geometry.cell(x, 0);
					Vector3f offset = alongX ? new Vector3f(along, 0, depth) : new Vector3f(depth, 0, along);
					frameDecor.parts.add(spawnShaped(level, white, p, offset,
							new Vector3f(EDGE_LINE, height, EDGE_LINE), DECOR_TAG, true));
				}
			}
			default -> {
			}
		}
		frameDecor.key = key;
	}

	// ------------------------------------------------------------------ events

	public void onEvent(ServerLevel level, BoardGeometry geometry, BlockfallGame game, GameEvent event) {
		switch (event) {
			case GameEvent.PieceSpawned spawned -> {
				// The next shape has just finished its drop: it becomes the falling shape, and the
				// shapes behind it move up a place.
				falling.discard();
				if (waitingShapes[0] == spawned.shape() && waiting[0].parts.size() == 4) {
					Displays dropped = waiting[0];
					for (int i = 0; i < waiting.length - 1; i++) {
						waiting[i] = waiting[i + 1];
						waitingShapes[i] = waitingShapes[i + 1];
					}
					waiting[waiting.length - 1] = falling;
					waitingShapes[waiting.length - 1] = null;
					falling = dropped;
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
				discardShapes();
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
			discardShapes();
			updateText(level, geometry, idleText);
			return;
		}

		// The falling shape.
		game.currentPiece().ifPresentOrElse(piece -> {
			ensureShape(level, falling, piece.shape(), piece.cells(), geometry, 0);
			moveTo(falling, piece.cells(), geometry, 0);
		}, falling::discard);

		// The waiting shapes. While the game waits to bring the next one in, each drops one place:
		// the next one into the board, the one in the sky down to just above the board.
		boolean entering = game.phase() == BlockfallGame.Phase.ENTERING;
		double progress = 0;
		if (entering) {
			enteringTicks++;
			double p = Math.min(1.0, (double) enteringTicks / Math.max(1, GameRules.DEFAULT.entryDelay()));
			progress = p * p; // speeds up as it falls
		} else {
			enteringTicks = 0;
		}
		List<Shape> next = game.nextShapes();
		for (int i = 0; i < waiting.length; i++) {
			if (i >= next.size()) {
				waiting[i].discard();
				waitingShapes[i] = null;
				continue;
			}
			Shape shape = next.get(i);
			List<Pos> landing = game.spawnPosition(shape).cells();
			int from = clampLift(level, geometry, landing, WAIT_LIFTS[i]);
			int to = i == 0 ? 0 : clampLift(level, geometry, landing, WAIT_LIFTS[i - 1]);
			double offset = from + (to - from) * progress;
			if (waitingShapes[i] != shape || waiting[i].parts.size() != 4) {
				waiting[i].discard();
				ensureShape(level, waiting[i], shape, landing, geometry, offset);
				waitingShapes[i] = shape;
				BlockPos top = geometry.cell(geometry.width() / 2, landing.get(0).y());
				level.sendParticles(ParticleTypes.POOF, top.getX() + 0.5, top.getY() + offset + 0.5, top.getZ() + 0.5,
						12, 1.0, 0.5, 1.0, 0.02);
			}
			moveTo(waiting[i], landing, geometry, offset);
		}

		updateText(level, geometry, (gameHeader != null && !gameHeader.equals("?") ? gameHeader + "\n" : "")
				+ "Score " + game.score() + "\nLines " + game.lines() + "\nLevel " + game.level()
				+ (note != null ? "\n\n" + note : game.isPaused() ? "\n(paused)" : ""));

		if (markerEnabled && game.phase() == BlockfallGame.Phase.FALLING && --markerTimer <= 0) {
			markerTimer = MARKER_INTERVAL;
			showLandingMarker(level, geometry, game.landingCells());
		}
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

	// ------------------------------------------------------------------ landing marker

	/**
	 * The landing marker: sparks traced along the outline of where the shape will land (every outside
	 * edge of the landing cells, on the board's face toward the player), refreshed every few ticks.
	 */
	private static void showLandingMarker(ServerLevel level, BoardGeometry geometry, List<Pos> landing) {
		Set<Pos> cells = new HashSet<>(landing);
		Direction right = geometry.facing().getClockWise();
		Direction front = geometry.facing().getOpposite();
		double rx = right.getStepX();
		double rz = right.getStepZ();
		for (Pos c : landing) {
			BlockPos p = geometry.cell(c.x(), c.y());
			// The centre of the cell's face toward the player.
			double cx = p.getX() + 0.5 + 0.5 * front.getStepX();
			double cy = p.getY() + 0.5;
			double cz = p.getZ() + 0.5 + 0.5 * front.getStepZ();
			// Each outside edge: (neighbour step along the board, neighbour step up).
			int[][] sides = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
			for (int[] side : sides) {
				if (cells.contains(new Pos(c.x() + side[0], c.y() + side[1]))) {
					continue;
				}
				for (int i = 0; i <= SPARKS_PER_EDGE; i++) {
					double t = (double) i / SPARKS_PER_EDGE - 0.5; // -0.5 to 0.5 along the edge
					double along = side[0] != 0 ? 0.5 * side[0] : t;
					double up = side[1] != 0 ? 0.5 * side[1] : t;
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
							cx + along * rx, cy + up, cz + along * rz, 1, 0, 0, 0, 0);
				}
			}
		}
	}

	// ------------------------------------------------------------------ cleanup

	private void discardShapes() {
		falling.discard();
		for (int i = 0; i < waiting.length; i++) {
			waiting[i].discard();
			waitingShapes[i] = null;
		}
	}

	/** Removes every entity this board made. */
	public void removeAll() {
		discardShapes();
		frameDecor.discard();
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
		for (Displays w : waiting) {
			owned.addAll(w.parts);
		}
		owned.addAll(frameDecor.parts);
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

	private void ensureShape(ServerLevel level, Displays displays, Shape shape, List<Pos> cells,
			BoardGeometry geometry, double yOffset) {
		BlockState look = theme.material(shape.cell()).vanillaLook();
		if (displays.look == look && displays.parts.size() == cells.size() && displays.intact()) {
			return;
		}
		displays.discard();
		for (Pos c : cells) {
			BlockPos p = geometry.cell(c.x(), c.y());
			displays.parts.add(spawnBlock(level, look, p.getX(), p.getY() + yOffset, p.getZ()));
		}
		displays.look = look;
	}

	private static void moveTo(Displays shape, List<Pos> cells, BoardGeometry geometry, double yOffset) {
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

	/** A full-size block display that glides when moved: for shapes. */
	private Display.BlockDisplay spawnBlock(ServerLevel level, BlockState look, double x, double y, double z) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).blockfall$setBlockState(look);
		((DisplayAccessor) d).blockfall$setPosRotInterpolationDuration(GLIDE_TICKS);
		((DisplayAccessor) d).blockfall$setViewRange(VIEW_RANGE);
		d.setPos(x, y, z);
		d.addTag(TAG);
		d.addTag(SHAPE_TAG);
		d.addTag(boardTag);
		level.addFreshEntity(d);
		return d;
	}

	/** A scaled block display at a block's corner, optionally always fully lit: for frame parts. */
	private Display.BlockDisplay spawnShaped(ServerLevel level, BlockState look, BlockPos at, Vector3f offset,
			Vector3f scale, String kindTag, boolean fullBright) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).blockfall$setBlockState(look);
		DisplayAccessor display = (DisplayAccessor) d;
		display.blockfall$setTransformation(new Transformation(offset, new Quaternionf(), scale, new Quaternionf()));
		if (fullBright) {
			display.blockfall$setBrightnessOverride(Brightness.FULL_BRIGHT);
		}
		display.blockfall$setViewRange(VIEW_RANGE);
		d.setPos(at.getX(), at.getY(), at.getZ());
		d.addTag(TAG);
		d.addTag(kindTag);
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

	/** A waiting spot's height above its entering spot, kept under the world's height limit. */
	private static int clampLift(ServerLevel level, BoardGeometry geometry, List<Pos> cells, int lift) {
		int top = Integer.MIN_VALUE;
		for (Pos c : cells) {
			top = Math.max(top, geometry.cell(c.x(), c.y()).getY());
		}
		return Math.max(0, Math.min(lift, level.getMaxY() - 1 - top));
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

	private static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
	}
}
