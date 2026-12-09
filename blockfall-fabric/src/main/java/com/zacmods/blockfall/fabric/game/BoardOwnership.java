package com.zacmods.blockfall.fabric.game;

import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Finds Board Cell and Frame blocks that no Game Base owns any more (for example after world editing),
 * so they can remove themselves instead of being stuck in the world.
 */
public final class BoardOwnership {
	/**
	 * How far, sideways, a base can be from a block of its board. A board is 12 wide around the
	 * column behind its base, and stands one block beyond it; the base is always below.
	 */
	private static final int REACH = 8;

	private BoardOwnership() {
	}

	/**
	 * True only if every chunk the owning base could be in is loaded and none of them has a base
	 * whose board uses this position. If in doubt, false.
	 */
	public static boolean isOrphan(ServerLevel level, BlockPos pos) {
		int minCx = (pos.getX() - REACH) >> 4;
		int maxCx = (pos.getX() + REACH) >> 4;
		int minCz = (pos.getZ() - REACH) >> 4;
		int maxCz = (pos.getZ() + REACH) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				if (!level.hasChunk(cx, cz)) {
					return false;
				}
			}
		}
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
					if (be instanceof GameBaseBlockEntity base && base.owns(pos)) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** Called from the blocks' random ticks. */
	public static void removeIfOrphan(ServerLevel level, BlockPos pos) {
		if (isOrphan(level, pos)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}
}
