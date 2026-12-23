package com.zacmods.blockfall.fabric.item;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Blockfall's items and item data. */
public final class ModItems {
	/** Which Game Base a Remote is linked to. */
	public static final DataComponentType<RemoteLink> REMOTE_LINK = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			Blockfall.id("remote_link"),
			DataComponentType.<RemoteLink>builder()
					.persistent(RemoteLink.CODEC)
					.networkSynchronized(RemoteLink.STREAM_CODEC)
					.build()
	);

	/**
	 * Controls a Game Base from a distance. Right-click a Game Base to link it; while held, the
	 * Blockfall keys, left click and right click drive that board. Most of the work happens in
	 * {@code RemoteControl} (server) and {@code RemoteKeys} (client).
	 */
	public static final Item REMOTE = register("remote", RemoteItem::new, new Item.Properties().stacksTo(1));

	/** The Game Base's item, which places the block. Registered here, after the blocks, so every loader accepts it. */
	public static final Item GAME_BASE = registerBlockItem(ModBlocks.GAME_BASE_ID, ModBlocks.GAME_BASE);

	private ModItems() {
	}

	/**
	 * Called by the loader when items may be registered (after the blocks); touching this class registers the
	 * fields above. The loader also puts the Game Base and the Remote in the Tools &amp; Utilities tab.
	 */
	public static void initialize() {
	}

	private static Item registerBlockItem(Identifier id, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Blockfall.id(name));
		Item item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
