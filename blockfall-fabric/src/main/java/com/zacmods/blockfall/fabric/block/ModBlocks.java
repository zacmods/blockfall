package com.zacmods.blockfall.fabric.block;

import com.zacmods.blockfall.fabric.Blockfall;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Blockfall's blocks. */
public final class ModBlocks {
	public static final BlockItemId GAME_BASE_ID = blockItemId("game_base");

	/**
	 * As tough as stone and needs a pickaxe, like stone. Drops itself (see its loot table). Its item is
	 * registered by {@code ModItems}, with the other items: Forge only takes items while it registers items.
	 */
	public static final Block GAME_BASE = registerBlockOnly(
			GAME_BASE_ID.block(),
			GameBaseBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
	);

	/** Squares of the board. Block only: no item, no loot table, bedrock-tough; random ticks find orphans. */
	public static final BoardCellBlock BOARD_CELL = (BoardCellBlock) registerBlockOnly(
			"board_cell",
			BoardCellBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).randomTicks()
	);

	/** The board's frame. Block only: no item, no loot table, bedrock-tough. */
	public static final Block FRAME = registerBlockOnly(
			"frame",
			FrameBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).randomTicks()
					// Some looks are invisible, so the frame never hides the faces of the blocks beside it.
					.noOcclusion()
					.lightLevel(state -> state.getValue(FrameBlock.LOOK) == FrameBlock.Look.LIGHT ? 15 : 0)
	);

	private ModBlocks() {
	}

	/**
	 * Called by the loader when blocks may be registered; touching this class registers the fields above.
	 * The loader also puts the Game Base in the Tools &amp; Utilities tab.
	 */
	public static void initialize() {
	}

	private static BlockItemId blockItemId(String name) {
		Identifier id = Blockfall.id(name);
		return BlockItemId.create(id, id);
	}

	private static Block registerBlockOnly(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		return registerBlockOnly(ResourceKey.create(Registries.BLOCK, Blockfall.id(name)), factory, properties);
	}

	private static Block registerBlockOnly(ResourceKey<Block> key, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		Block block = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}
}
