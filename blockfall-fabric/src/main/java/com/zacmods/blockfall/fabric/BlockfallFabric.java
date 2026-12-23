package com.zacmods.blockfall.fabric;

import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.block.entity.ModBlockEntities;
import com.zacmods.blockfall.fabric.command.BlockfallCommands;
import com.zacmods.blockfall.fabric.game.LoadedBases;
import com.zacmods.blockfall.fabric.item.ModComponents;
import com.zacmods.blockfall.fabric.item.ModItems;
import com.zacmods.blockfall.fabric.network.ApplySetupPayload;
import com.zacmods.blockfall.fabric.network.BigMessagePayload;
import com.zacmods.blockfall.fabric.network.OpenSetupPayload;
import com.zacmods.blockfall.fabric.network.RemoteActionPayload;
import com.zacmods.blockfall.fabric.network.RemoteControl;
import com.zacmods.blockfall.fabric.network.RemoteInputPayload;
import com.zacmods.blockfall.fabric.network.SetupNetworking;
import com.zacmods.blockfall.fabric.platform.Platform;
import java.util.function.BiFunction;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Fabric's entrypoint: runs on both the client and the server when the mod loads. */
public class BlockfallFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		Platform.install(new Platform.Hooks() {
			@Override
			public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
				return ServerPlayNetworking.canSend(player, type);
			}

			@Override
			public void send(ServerPlayer player, CustomPacketPayload payload) {
				ServerPlayNetworking.send(player, payload);
			}

			@Override
			public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory,
					Block block) {
				return FabricBlockEntityTypeBuilder.<T>create(factory::apply, block).build();
			}
		});

		ModComponents.initialize();
		ModBlocks.initialize();
		ModItems.initialize();
		ModBlockEntities.initialize();
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> {
			tab.accept(ModBlocks.GAME_BASE.asItem());
			tab.accept(ModItems.REMOTE);
		});

		PayloadTypeRegistry.clientboundPlay().register(BigMessagePayload.TYPE, BigMessagePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenSetupPayload.TYPE, OpenSetupPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ApplySetupPayload.TYPE, ApplySetupPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoteInputPayload.TYPE, RemoteInputPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoteActionPayload.TYPE, RemoteActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ApplySetupPayload.TYPE,
				(payload, context) -> SetupNetworking.apply(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(RemoteInputPayload.TYPE,
				(payload, context) -> RemoteControl.handleInput(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(RemoteActionPayload.TYPE,
				(payload, context) -> RemoteControl.handleAction(context.player(), payload));

		// While a Remote is held, left and right click belong to the game (see RemoteControl).
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) ->
				RemoteControl.holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				RemoteControl.holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				RemoteControl.blocksUse(player, level, hit.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				RemoteControl.holdsRemote(player) ? InteractionResult.FAIL : InteractionResult.PASS);

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(BlockfallCommands.command()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LoadedBases.clear());

		if (SmokeTest.enable()) {
			ServerLifecycleEvents.SERVER_STARTED.register(SmokeTest::onServerStarted);
			ServerTickEvents.END_SERVER_TICK.register(SmokeTest::onTick);
		}
		Blockfall.LOGGER.info("Blockfall loaded");
	}
}
