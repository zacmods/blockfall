package com.zacmods.blockfall.fabric.platform;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The few things the shared code needs from the mod loader on the server side. Fabric, NeoForge and Forge
 * each install their own {@link Hooks} first thing when the mod loads; everything else in the mod is
 * plain Minecraft code that all the loaders share.
 */
public final class Platform {
	public interface Hooks {
		/** True if this player's game has Blockfall installed and can receive {@code type}. */
		boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

		/** Sends a Blockfall packet to one player. */
		void send(ServerPlayer player, CustomPacketPayload payload);

		/** A new (not yet registered) block entity type for {@code block}. */
		<T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block block);
	}

	private static Hooks hooks;

	private Platform() {
	}

	public static void install(Hooks loaderHooks) {
		hooks = loaderHooks;
	}

	public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return hooks().canSend(player, type);
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		hooks().send(player, payload);
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory,
			Block block) {
		return hooks().blockEntityType(factory, block);
	}

	private static Hooks hooks() {
		if (hooks == null) {
			throw new IllegalStateException("Blockfall's loader hooks weren't installed");
		}
		return hooks;
	}
}
