package com.zacmods.blockfall.neoforge;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.client.BigMessages;
import com.zacmods.blockfall.fabric.client.ClientPlatform;
import com.zacmods.blockfall.fabric.client.RemoteKeys;
import com.zacmods.blockfall.fabric.client.SetupScreen;
import com.zacmods.blockfall.fabric.network.BigMessagePayload;
import com.zacmods.blockfall.fabric.network.OpenSetupPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge's client entrypoint: runs on the client only, after {@link BlockfallNeoForge}. */
@Mod(value = Blockfall.MOD_ID, dist = Dist.CLIENT)
public final class BlockfallNeoForgeClient {
	/** Filled when RemoteKeys creates its keys, then handed to NeoForge in RegisterKeyMappingsEvent. */
	private static final List<KeyMapping.Category> CATEGORIES = new ArrayList<>();
	private static final List<KeyMapping> KEYS = new ArrayList<>();

	public BlockfallNeoForgeClient(IEventBus modBus) {
		ClientPlatform.install(new ClientPlatform.Hooks() {
			@Override
			public boolean canSend(CustomPacketPayload.Type<?> type) {
				ClientPacketListener connection = Minecraft.getInstance().getConnection();
				return connection != null && connection.hasChannel(type);
			}

			@Override
			public void send(CustomPacketPayload payload) {
				ClientPacketDistributor.sendToServer(payload);
			}

			@Override
			public KeyMapping.Category keyCategory(Identifier id) {
				KeyMapping.Category category = new KeyMapping.Category(id);
				CATEGORIES.add(category);
				return category;
			}

			@Override
			public KeyMapping registerKey(KeyMapping key) {
				KEYS.add(key);
				return key;
			}
		});

		modBus.addListener((RegisterKeyMappingsEvent event) -> {
			RemoteKeys.initialize(); // creates the keys, which land in the lists above
			CATEGORIES.forEach(event::registerCategory);
			KEYS.forEach(event::register);
		});
		modBus.addListener((RegisterGuiLayersEvent event) -> {
			event.registerBelow(VanillaGuiLayers.CHAT, Blockfall.id("remote_hint"), RemoteKeys::extractHint);
			event.registerBelow(VanillaGuiLayers.CHAT, Blockfall.id("big_messages"), BigMessages::extract);
		});
		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> {
			event.register(BigMessagePayload.TYPE, (payload, context) -> BigMessages.show(payload));
			event.register(OpenSetupPayload.TYPE, (payload, context) ->
					Minecraft.getInstance().gui.setScreen(new SetupScreen(payload.pos(), payload.settings())));
		});
		// Start of the tick: before vanilla reads attack and use, so the Remote gets the clicks first.
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> RemoteKeys.onTick(Minecraft.getInstance()));
	}
}
