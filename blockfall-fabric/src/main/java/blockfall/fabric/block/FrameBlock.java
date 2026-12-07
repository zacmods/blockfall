package blockfall.fabric.block;

import blockfall.fabric.game.BoardOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The board's frame. Only the game places and removes it; no item, no drops, bedrock-tough. If its
 * Game Base is gone, it removes itself on a random tick.
 */
public class FrameBlock extends Block {
	public FrameBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BoardOwnership.removeIfOrphan(level, pos);
	}
}
