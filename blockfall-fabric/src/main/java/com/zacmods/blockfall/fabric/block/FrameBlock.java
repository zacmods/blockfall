package com.zacmods.blockfall.fabric.block;

import com.zacmods.blockfall.fabric.game.BoardOwnership;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The board's frame. Only the game places and removes it; no item, no drops, bedrock-tough. If its
 * Game Base is gone, it removes itself on a random tick. {@link #LOOK} picks how it looks.
 */
public class FrameBlock extends Block {
	/** How a Frame block looks. Each maps to a model in the frame's block-state file. */
	public enum Look implements StringRepresentable {
		METAL,
		COPPER,
		/** Invisible but solid: under the Glass frame's glass displays. */
		HIDDEN,
		/** Invisible, solid and giving off full light: inside the Light beams. */
		LIGHT;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);

	public FrameBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LOOK, Look.METAL));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LOOK);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BoardOwnership.removeIfOrphan(level, pos);
	}
}
