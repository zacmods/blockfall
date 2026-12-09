package com.zacmods.blockfall.fabric.item;

import com.zacmods.blockfall.fabric.Blockfall;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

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

	private ModItems() {
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> tab.accept(REMOTE));
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Blockfall.id(name));
		Item item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
