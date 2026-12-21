package com.zacmods.blockfall.fabric.block.entity;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.platform.Platform;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<GameBaseBlockEntity> GAME_BASE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Blockfall.id("game_base"),
			Platform.blockEntityType(GameBaseBlockEntity::new, ModBlocks.GAME_BASE)
	);

	private ModBlockEntities() {
	}

	/** Called by the loader when block entity types may be registered; touching this class registers the field above. */
	public static void initialize() {
	}
}
