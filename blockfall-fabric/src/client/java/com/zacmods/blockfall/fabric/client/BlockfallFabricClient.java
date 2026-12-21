package com.zacmods.blockfall.fabric.client;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.network.BigMessagePayload;
import com.zacmods.blockfall.fabric.network.OpenSetupPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Fabric's client entrypoint: runs on the client only. */
public class BlockfallFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlatform.install(new ClientPlatform.Hooks() {
			@Override
			public boolean canSend(CustomPacketPayload.Type<?> type) {
				return ClientPlayNetworking.canSend(type);
			}

			@Override
			public void send(CustomPacketPayload payload) {
				ClientPlayNetworking.send(payload);
			}

			@Override
			public KeyMapping.Category keyCategory(Identifier id) {
				return KeyMapping.Category.register(id);
			}

			@Override
			public KeyMapping registerKey(KeyMapping key) {
				return KeyMappingHelper.registerKeyMapping(key);
			}
		});

		RemoteKeys.initialize();
		// Start of the tick: before vanilla reads attack and use, so the Remote gets the clicks first.
		ClientTickEvents.START_CLIENT_TICK.register(RemoteKeys::onTick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Blockfall.id("remote_hint"), RemoteKeys::extractHint);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Blockfall.id("big_messages"), BigMessages::extract);

		ClientPlayNetworking.registerGlobalReceiver(BigMessagePayload.TYPE, (payload, context) -> BigMessages.show(payload));
		ClientPlayNetworking.registerGlobalReceiver(OpenSetupPayload.TYPE,
				(payload, context) -> context.client().gui.setScreen(new SetupScreen(payload.pos(), payload.settings())));
	}
}
