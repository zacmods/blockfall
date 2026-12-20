package com.zacmods.blockfall.fabric.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Board Cell looks like. Each value borrows a vanilla block's model, so a cell looks like
 * that block but is still a Board Cell: it drops nothing and only the game can place or remove it.
 * Themes ({@link com.zacmods.blockfall.fabric.game.BlockTheme}) pick which of these each shape uses.
 *
 * <p>To add a look: add a value here named exactly like the vanilla block's id (PINK_WOOL for
 * minecraft:pink_wool), with that block. The build writes the Board Cell's block-state file from this
 * list, so nothing else needs editing. Before 26.3, dyed blocks and copper are plain fields
 * ({@code Blocks.PINK_WOOL}, {@code Blocks.COPPER_BLOCK}), not color or weathering collections.
 */
public enum CellMaterial implements StringRepresentable {
	// Builder
	BRICKS(Blocks.BRICKS),
	PRISMARINE_BRICKS(Blocks.PRISMARINE_BRICKS),
	OAK_PLANKS(Blocks.OAK_PLANKS),
	PURPUR_BLOCK(Blocks.PURPUR_BLOCK),
	LAPIS_BLOCK(Blocks.LAPIS_BLOCK),
	HONEYCOMB_BLOCK(Blocks.HONEYCOMB_BLOCK),
	QUARTZ_BLOCK(Blocks.QUARTZ_BLOCK),
	COBBLED_DEEPSLATE(Blocks.COBBLED_DEEPSLATE),
	// Concrete
	RED_CONCRETE(Blocks.RED_CONCRETE),
	LIGHT_BLUE_CONCRETE(Blocks.LIGHT_BLUE_CONCRETE),
	LIME_CONCRETE(Blocks.LIME_CONCRETE),
	ORANGE_CONCRETE(Blocks.ORANGE_CONCRETE),
	YELLOW_CONCRETE(Blocks.YELLOW_CONCRETE),
	MAGENTA_CONCRETE(Blocks.MAGENTA_CONCRETE),
	CYAN_CONCRETE(Blocks.CYAN_CONCRETE),
	GRAY_CONCRETE(Blocks.GRAY_CONCRETE),
	// Wool
	PINK_WOOL(Blocks.PINK_WOOL),
	BLUE_WOOL(Blocks.BLUE_WOOL),
	YELLOW_WOOL(Blocks.YELLOW_WOOL),
	RED_WOOL(Blocks.RED_WOOL),
	GREEN_WOOL(Blocks.GREEN_WOOL),
	WHITE_WOOL(Blocks.WHITE_WOOL),
	PURPLE_WOOL(Blocks.PURPLE_WOOL),
	GRAY_WOOL(Blocks.GRAY_WOOL),
	// Terracotta
	YELLOW_TERRACOTTA(Blocks.YELLOW_TERRACOTTA),
	CYAN_TERRACOTTA(Blocks.CYAN_TERRACOTTA),
	ORANGE_TERRACOTTA(Blocks.ORANGE_TERRACOTTA),
	RED_TERRACOTTA(Blocks.RED_TERRACOTTA),
	LIGHT_BLUE_TERRACOTTA(Blocks.LIGHT_BLUE_TERRACOTTA),
	LIME_TERRACOTTA(Blocks.LIME_TERRACOTTA),
	WHITE_TERRACOTTA(Blocks.WHITE_TERRACOTTA),
	BROWN_TERRACOTTA(Blocks.BROWN_TERRACOTTA),
	// Ore blocks (cosmetic only: Board Cells drop nothing). Lapis block is shared with Builder.
	REDSTONE_BLOCK(Blocks.REDSTONE_BLOCK),
	DIAMOND_BLOCK(Blocks.DIAMOND_BLOCK),
	GOLD_BLOCK(Blocks.GOLD_BLOCK),
	EMERALD_BLOCK(Blocks.EMERALD_BLOCK),
	COPPER_BLOCK(Blocks.COPPER_BLOCK),
	IRON_BLOCK(Blocks.IRON_BLOCK),
	COAL_BLOCK(Blocks.COAL_BLOCK),
	/** Rows being cleared flash with this for a moment, in every theme. */
	SEA_LANTERN(Blocks.SEA_LANTERN);

	private final String name;
	private final Block look;

	CellMaterial(Block look) {
		this.name = name().toLowerCase(Locale.ROOT);
		this.look = look;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/**
	 * The vanilla block this material looks like. Used for the falling shape's display entities and
	 * for break particles.
	 */
	public BlockState vanillaLook() {
		return look.defaultBlockState();
	}
}
