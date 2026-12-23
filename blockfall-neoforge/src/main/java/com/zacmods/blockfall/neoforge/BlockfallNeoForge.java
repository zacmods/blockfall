package com.zacmods.blockfall.neoforge;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.SmokeTest;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge's entrypoint: runs on both the client and the server when the mod loads. */
@Mod(Blockfall.MOD_ID)
public final class BlockfallNeoForge {
	public BlockfallNeoForge(IEventBus modBus) {
		Platform.install(new Platform.Hooks() {
			@Override
			public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
				return player.connection != null && player.connection.hasChannel(type);
			}

			@Override
			public void send(ServerPlayer player, CustomPacketPayload payload) {
				PacketDistributor.sendToPlayer(player, payload);
			}

			@Override
			public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory,
					Block block) {
				return new BlockEntityType<>(factory::apply, block);
			}
		});

		modBus.addListener(BlockfallNeoForge::register);
		modBus.addListener(BlockfallNeoForge::registerPayloads);
		modBus.addListener(BlockfallNeoForge::addToCreativeTab);

		IEventBus game = NeoForge.EVENT_BUS;
		// While a Remote is held, left and right click belong to the game (see RemoteControl).
		game.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
			if (RemoteControl.holdsRemote(event.getEntity())) {
				event.setCanceled(true);
			}
		});
		game.addListener((AttackEntityEvent event) -> {
			if (RemoteControl.holdsRemote(event.getEntity())) {
				event.setCanceled(true);
			}
		});
		game.addListener((PlayerInteractEvent.RightClickBlock event) -> {
			if (RemoteControl.blocksUse(event.getEntity(), event.getLevel(), event.getPos())) {
				event.setCanceled(true);
				event.setCancellationResult(InteractionResult.FAIL);
			}
		});
		game.addListener((PlayerInteractEvent.EntityInteract event) -> {
			if (RemoteControl.holdsRemote(event.getEntity())) {
				event.setCanceled(true);
				event.setCancellationResult(InteractionResult.FAIL);
			}
		});

		game.addListener((RegisterCommandsEvent event) -> event.getDispatcher().register(BlockfallCommands.command()));
		game.addListener((ServerStoppedEvent event) -> LoadedBases.clear());

		if (SmokeTest.enable()) {
			game.addListener((ServerStartedEvent event) -> SmokeTest.onServerStarted(event.getServer()));
			game.addListener((ServerTickEvent.Post event) -> SmokeTest.onTick(event.getServer()));
		}
		Blockfall.LOGGER.info("Blockfall loaded");
	}

	/**
	 * NeoForge only lets mods register while it posts these events, so this is when the shared classes
	 * are first touched (which registers their fields). Blocks come first, then items (the Game Base's
	 * item included); block entity types and the Remote's data component each go in their own event.
	 */
	private static void register(RegisterEvent event) {
		if (event.getRegistryKey().equals(Registries.BLOCK)) {
			ModBlocks.initialize();
		} else if (event.getRegistryKey().equals(Registries.ITEM)) {
			ModItems.initialize();
		} else if (event.getRegistryKey().equals(Registries.BLOCK_ENTITY_TYPE)) {
			ModBlockEntities.initialize();
		} else if (event.getRegistryKey().equals(Registries.DATA_COMPONENT_TYPE)) {
			ModComponents.initialize();
		}
	}

	/**
	 * Optional, so a player without Blockfall can still join: they get titles and action-bar text
	 * instead of the big messages, as on Fabric. The client registers its own handlers for the two
	 * server-to-client packets (see BlockfallNeoForgeClient).
	 */
	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1").optional();
		registrar.playToClient(BigMessagePayload.TYPE, BigMessagePayload.CODEC);
		registrar.playToClient(OpenSetupPayload.TYPE, OpenSetupPayload.CODEC);
		registrar.playToServer(ApplySetupPayload.TYPE, ApplySetupPayload.CODEC,
				(payload, context) -> SetupNetworking.apply((ServerPlayer) context.player(), payload));
		registrar.playToServer(RemoteInputPayload.TYPE, RemoteInputPayload.CODEC,
				(payload, context) -> RemoteControl.handleInput((ServerPlayer) context.player(), payload));
		registrar.playToServer(RemoteActionPayload.TYPE, RemoteActionPayload.CODEC,
				(payload, context) -> RemoteControl.handleAction((ServerPlayer) context.player(), payload));
	}

	private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			event.accept(ModBlocks.GAME_BASE);
			event.accept(ModItems.REMOTE);
		}
	}
}
