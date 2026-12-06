package blockfall.fabric.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * One square of a shape on the board. Only the game places and removes these. They have no item
 * and no loot table, and they copy bedrock's toughness: unbreakable in survival, blast-proof,
 * and pistons can't move them. If something removes one anyway, the game puts it back.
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

	public BlockState withMaterial(CellMaterial material) {
		return defaultBlockState().setValue(MATERIAL, material);
	}
}
