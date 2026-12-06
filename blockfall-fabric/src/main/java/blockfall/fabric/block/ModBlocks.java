package blockfall.fabric.block;

import blockfall.fabric.Blockfall;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Blockfall's blocks. Stage 1 has only the Game Base. */
public final class ModBlocks {
	public static final BlockItemId GAME_BASE_ID = blockItemId("game_base");

	/** As tough as stone and needs a pickaxe, like stone. Drops itself (see its loot table). */
	public static final Block GAME_BASE = register(
			GAME_BASE_ID,
			GameBaseBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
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
}
