package com.zacmods.blockfall.fabric.network;

import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import com.zacmods.blockfall.fabric.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The setup menu's server side: opening it, and checking and applying what comes back. */
public final class SetupNetworking {
	/** How close a player must be to the base to change its settings. */
	private static final double REACH = 10.0;

	private SetupNetworking() {
	}

	/**
	 * Opens the menu on the player's screen. Returns false if their game can't show it (no mod on the
	 * client), so the caller can fall back to starting with the saved settings.
	 */
	public static boolean open(ServerPlayer player, GameBaseBlockEntity base) {
		if (!Platform.canSend(player, OpenSetupPayload.TYPE)) {
			return false;
		}
		Platform.send(player, new OpenSetupPayload(base.getBlockPos(), base.settings()));
		return true;
	}

	/** The setup menu's choices arrived from a player's client (the loader calls this on the server thread). */
	public static void apply(ServerPlayer player, ApplySetupPayload payload) {
		BlockPos pos = payload.pos();
		ServerLevel level = (ServerLevel) player.level();
		if (pos.distSqr(player.blockPosition()) > REACH * REACH || !level.isLoaded(pos)
				|| !(level.getBlockEntity(pos) instanceof GameBaseBlockEntity base)) {
			return;
		}
		if (base.isRunning()) {
			Popups.info(player, Component.literal("Stop the game first (sneak and right-click the base)."));
			return;
		}
		BoardSettings settings = payload.settings();
		base.applySettings(settings);
		if (payload.start()) {
			Component problem = base.prepare(level);
			Popups.info(player, problem != null ? problem : Component.literal("Board ready on "
					+ BoardSettings.difficultyLabel(settings.difficulty())
					+ ". Get into position, then press a game key with the Remote."));
		}
	}
}
