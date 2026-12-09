package com.zacmods.blockfall.fabric.block;

import com.zacmods.blockfall.fabric.Blockfall;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Blockfall's blocks. */
public final class ModBlocks {
	public static final BlockItemId GAME_BASE_ID = blockItemId("game_base");

	/** As tough as stone and needs a pickaxe, like stone. Drops itself (see its loot table). */
	public static final Block GAME_BASE = register(
			GAME_BASE_ID,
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

	/** Called from the mod initializer, which also forces the fields above to register. */
	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> tab.accept(GAME_BASE.asItem()));
	}

	private static BlockItemId blockItemId(String name) {
		Identifier id = Blockfall.id(name);
		return BlockItemId.create(id, id);
	}

	private static Block register(BlockItemId id, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		Block block = factory.apply(properties.setId(id.block()));
		Registry.register(BuiltInRegistries.BLOCK, id.block(), block);

		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);

		return block;
	}

	private static Block registerBlockOnly(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Blockfall.id(name));
		Block block = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}
}
