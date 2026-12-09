package com.zacmods.blockfall.fabric.block;

import com.zacmods.blockfall.fabric.game.BoardOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * One square of a shape on the board. Only the game places and removes these. They have no item
 * and no loot table, and they copy bedrock's toughness: unbreakable in survival, blast-proof,
 * and pistons can't move them. If something removes one anyway, the game puts it back. If the
 * Game Base is gone, the cell removes itself.
 */
public class BoardCellBlock extends Block {
	public static final EnumProperty<CellMaterial> MATERIAL = EnumProperty.create("material", CellMaterial.class);

	public BoardCellBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(MATERIAL, CellMaterial.BRICKS));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MATERIAL);
	}

	/** A cell whose Game Base is gone removes itself (random ticks happen near players). */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BoardOwnership.removeIfOrphan(level, pos);
	}

	public BlockState withMaterial(CellMaterial material) {
		return defaultBlockState().setValue(MATERIAL, material);
	}
}
