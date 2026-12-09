package com.zacmods.blockfall.fabric.game;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Where a board stands in the world.
 *
 * <p>The board stands upright one block beyond the Game Base, in the direction the player was
 * facing when placing it. Its bottom frame row is level with the base, and board column 5 is
 * directly behind the base. Board x runs to the player's right ({@code facing.getClockWise()}),
 * board y runs up. The frame has a bottom row and two side columns; the top is open so shapes
 * can drop in, and the hidden entry rows sit just above it.
 */
public record BoardGeometry(BlockPos base, Direction facing, int width, int visibleHeight, int hiddenRows) {

	public int totalHeight() {
		return visibleHeight + hiddenRows;
	}

	/** World position of board cell (x, y). x = -1 and x = width are the side frame columns, y = -1 the bottom row. */
	public BlockPos cell(int x, int y) {
		Direction right = facing.getClockWise();
		return base.relative(facing, 1).relative(right, x - width / 2).above(1 + y);
	}

	/** Every frame block: bottom row (with corners) and the two side columns. */
	public List<BlockPos> frame() {
		List<BlockPos> out = new ArrayList<>();
		for (int x = -1; x <= width; x++) {
			out.add(cell(x, -1));
		}
		for (int y = 0; y < visibleHeight; y++) {
			out.add(cell(-1, y));
			out.add(cell(width, y));
		}
		return out;
	}

	/** Every cell a shape can occupy, including the hidden entry rows above the frame. */
	public List<BlockPos> playfield() {
		List<BlockPos> out = new ArrayList<>();
		for (int y = 0; y < totalHeight(); y++) {
			for (int x = 0; x < width; x++) {
				out.add(cell(x, y));
			}
		}
		return out;
	}

	/** Frame plus playfield: the space that must be clear before building. */
	public List<BlockPos> footprint() {
		List<BlockPos> out = new ArrayList<>(frame());
		out.addAll(playfield());
		return out;
	}
}
