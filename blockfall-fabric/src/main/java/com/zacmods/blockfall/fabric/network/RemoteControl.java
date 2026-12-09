package com.zacmods.blockfall.fabric.network;

import com.zacmods.blockfall.core.Input;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import com.zacmods.blockfall.fabric.item.ModItems;
import com.zacmods.blockfall.fabric.item.RemoteLink;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The server side of the Remote. The server owns the game: the client only reports which keys went
 * down or up, and every report is checked here before it reaches a board.
 */
public final class RemoteControl {
	private RemoteControl() {
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(RemoteInputPayload.TYPE, RemoteInputPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RemoteInputPayload.TYPE,
				(payload, context) -> handle(context.player(), payload));
		PayloadTypeRegistry.serverboundPlay().register(RemoteActionPayload.TYPE, RemoteActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RemoteActionPayload.TYPE,
				(payload, context) -> handleAction(context.player(), payload));
		registerGuards();
	}

	/**
	 * While a Remote is held, left and right click belong to the game: no breaking or hitting, and no
	 * using blocks or entities. The one exception is right-clicking a Game Base, which links the Remote.
	 * These run on both client and server.
	 */
	private static void registerGuards() {
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
				holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				holdsRemote(player) && !level.getBlockState(hit.getBlockPos()).is(ModBlocks.GAME_BASE)
						? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	public static boolean holdsRemote(Player player) {
		return !player.isSpectator() && player.getMainHandItem().is(ModItems.REMOTE);
	}

	private static void handle(ServerPlayer player, RemoteInputPayload payload) {
		Input[] inputs = Input.values();
		if (payload.input() < 0 || payload.input() >= inputs.length) {
			return;
		}
		GameBaseBlockEntity base = linkedBase(player, payload.pressed());
		if (base != null) {
			base.remoteInput(player, inputs[payload.input()], payload.pressed());
		}
	}

	private static void handleAction(ServerPlayer player, RemoteActionPayload payload) {
		GameBaseBlockEntity base = linkedBase(player, true);
		if (base == null) {
			return;
		}
		if (payload.action() == RemoteActionPayload.PAUSE) {
			base.remotePause(player);
		} else if (payload.action() == RemoteActionPayload.STOP) {
			base.remoteStop(player);
		}
	}

	/**
	 * The Game Base the player's Remote is linked to, if they hold it, it's in their dimension, within
	 * range and loaded. Otherwise null, with a message to the player when {@code explain} is set.
	 */
	private static GameBaseBlockEntity linkedBase(ServerPlayer player, boolean explain) {
		boolean pressed = explain;
		ItemStack stack = player.getMainHandItem();
		if (!holdsRemote(player)) {
			return null;
		}
		RemoteLink link = stack.get(ModItems.REMOTE_LINK);
		if (link == null) {
			if (pressed) {
				Popups.info(player, Component.literal("This Remote isn't linked. Right-click a Game Base with it."));
			}
			return null;
		}
		ServerLevel level = (ServerLevel) player.level();
		GlobalPos target = link.target();
		if (!target.dimension().equals(level.dimension())) {
			if (pressed) {
				Popups.info(player, Component.literal("This Remote's board is in another dimension."));
			}
			return null;
		}
		BlockPos pos = target.pos();
		if (!inRange(player, pos)) {
			if (pressed) {
				Popups.info(player, Component.literal("Too far from the board (" + GameBaseBlockEntity.RANGE
						+ " blocks max)."));
			}
			return null;
		}
		if (!level.isLoaded(pos)) {
			return null;
		}
		if (level.getBlockEntity(pos) instanceof GameBaseBlockEntity base) {
			return base;
		}
		if (pressed) {
			Popups.info(player, Component.literal("The linked Game Base is gone."));
		}
		return null;
	}

	/** True while the player holds a Remote linked to this base, in its dimension and within range. */
	public static boolean controls(ServerPlayer player, GameBaseBlockEntity base) {
		if (!holdsRemote(player) || player.level() != base.getLevel()) {
			return false;
		}
		RemoteLink link = player.getMainHandItem().get(ModItems.REMOTE_LINK);
		return link != null
				&& link.target().dimension().equals(player.level().dimension())
				&& link.target().pos().equals(base.getBlockPos())
				&& inRange(player, base.getBlockPos());
	}

	private static boolean inRange(ServerPlayer player, BlockPos pos) {
		double range = GameBaseBlockEntity.RANGE;
		return pos.distSqr(player.blockPosition()) <= range * range;
	}
}
