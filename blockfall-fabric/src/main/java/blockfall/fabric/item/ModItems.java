package blockfall.fabric.item;

import blockfall.fabric.Blockfall;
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
	 * Blockfall keys, left click and right click drive that board. The work happens in
	 * {@code RemoteControl} (server) and {@code RemoteKeys} (client), so this is a plain item.
	 */
	public static final Item REMOTE = register("remote", new Item.Properties().stacksTo(1));

	private ModItems() {
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> tab.accept(REMOTE));
	}

	private static Item register(String name, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Blockfall.id(name));
		Item item = new Item(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
