package com.zacmods.blockfall.fabric;

import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.block.entity.ModBlockEntities;
import com.zacmods.blockfall.fabric.command.BlockfallCommands;
import com.zacmods.blockfall.fabric.game.LoadedBases;
import com.zacmods.blockfall.fabric.item.ModItems;
import com.zacmods.blockfall.fabric.network.Popups;
import com.zacmods.blockfall.fabric.network.RemoteControl;
import com.zacmods.blockfall.fabric.network.SetupNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Runs on both the client and the server when the mod loads. */
public class Blockfall implements ModInitializer {
	public static final String MOD_ID = "blockfall";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.initialize();
		ModItems.initialize();
		ModBlockEntities.initialize();
		RemoteControl.initialize();
		SetupNetworking.initialize();
		Popups.initialize();
		BlockfallCommands.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LoadedBases.clear());
		SmokeTest.registerIfEnabled();
		LOGGER.info("Blockfall loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
