package com.zacmods.blockfall.forge;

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
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Forge's client side: set up by {@link BlockfallForge} on the client only, so a dedicated server
 * never loads this class (or the screens and HUD code it reaches).
 */
final class BlockfallForgeClient {
	/** Filled when RemoteKeys creates its keys, then handed to Forge in RegisterKeyMappingsEvent. */
	private static final List<KeyMapping> KEYS = new ArrayList<>();

	private BlockfallForgeClient() {
	}

	static void initialize() {
		ClientPlatform.install(new ClientPlatform.Hooks() {
			@Override
			public boolean canSend(CustomPacketPayload.Type<?> type) {
				ClientPacketListener connection = Minecraft.getInstance().getConnection();
				return connection != null && BlockfallForge.CHANNEL.isRemotePresent(connection.getConnection());
			}

			@Override
			public void send(CustomPacketPayload payload) {
				BlockfallForge.CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
			}

			@Override
			public KeyMapping.Category keyCategory(Identifier id) {
				// Forge has no registration step of its own for categories; vanilla's list is enough.
				return KeyMapping.Category.register(id);
			}

			@Override
			public KeyMapping registerKey(KeyMapping key) {
				KEYS.add(key);
				return key;
			}
		});

		RegisterKeyMappingsEvent.BUS.addListener(event -> {
			RemoteKeys.initialize(); // creates the keys, which land in the list above
			KEYS.forEach(event::register);
		});
		AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw()
				.addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, Blockfall.id("remote_hint"), ForgeLayeredDraw.CHAT_OVERLAY,
						(graphics, delta) -> RemoteKeys.extractHint(graphics))
				.addBelow(ForgeLayeredDraw.POST_SLEEP_STACK, Blockfall.id("big_messages"), ForgeLayeredDraw.CHAT_OVERLAY,
						(graphics, delta) -> BigMessages.extract(graphics)));
		// Start of the tick: before vanilla reads attack and use, so the Remote gets the clicks first.
		TickEvent.ClientTickEvent.Pre.BUS.addListener(event -> RemoteKeys.onTick(Minecraft.getInstance()));
	}

	/** A big on-screen message from the server (on the game thread). */
	static void showBigMessage(BigMessagePayload payload) {
		BigMessages.show(payload);
	}

	/** The server asks to open a Game Base's setup menu (on the game thread). */
	static void openSetup(OpenSetupPayload payload) {
		Minecraft.getInstance().gui.setScreen(new SetupScreen(payload.pos(), payload.settings()));
	}
}
