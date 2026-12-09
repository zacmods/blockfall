package com.zacmods.blockfall.fabric.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Every message Blockfall shows a player. With the mod on their client they get big on-screen text
 * ({@link BigMessagePayload}); without it, the countdown falls back to Minecraft's title and the rest
 * to the action bar.
 */
public final class Popups {
	private Popups() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(BigMessagePayload.TYPE, BigMessagePayload.CODEC);
	}

	/** A countdown number ("3", "2", "1"), or "Go!" when {@code go}: huge, in the middle of the screen. */
	public static void countdown(ServerPlayer player, String text, boolean go) {
		if (canShow(player)) {
			ServerPlayNetworking.send(player, new BigMessagePayload(text, go ? BigMessagePayload.GO : BigMessagePayload.COUNTDOWN));
		} else {
			player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 20, 5));
			player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(text)));
		}
	}

	/** Something that just happened in the game (a line clear, a level up): large, above the middle. */
	public static void popup(ServerPlayer player, String text) {
		if (canShow(player)) {
			ServerPlayNetworking.send(player, new BigMessagePayload(text, BigMessagePayload.POPUP));
		} else {
			player.sendOverlayMessage(Component.literal(text));
		}
	}

	/** Information or a hint for the player (paused, linked, too far...): smaller, and stays longer. */
	public static void info(Player player, Component text) {
		if (player instanceof ServerPlayer serverPlayer && canShow(serverPlayer)) {
			ServerPlayNetworking.send(serverPlayer, new BigMessagePayload(text.getString(), BigMessagePayload.INFO));
		} else {
			player.sendOverlayMessage(text);
		}
	}

	private static boolean canShow(ServerPlayer player) {
		return ServerPlayNetworking.canSend(player, BigMessagePayload.TYPE);
	}
}
