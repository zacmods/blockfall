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
 * list, so nothing else needs editing. Since 26.2, dyed blocks come in color collections
 * ({@code Blocks.WOOL.pink()}) and copper in a weathering collection ({@code Blocks.COPPER_BLOCK.weathering().unaffected()}).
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
	RED_CONCRETE(Blocks.CONCRETE.red()),
	LIGHT_BLUE_CONCRETE(Blocks.CONCRETE.lightBlue()),
	LIME_CONCRETE(Blocks.CONCRETE.lime()),
	ORANGE_CONCRETE(Blocks.CONCRETE.orange()),
	YELLOW_CONCRETE(Blocks.CONCRETE.yellow()),
	MAGENTA_CONCRETE(Blocks.CONCRETE.magenta()),
	CYAN_CONCRETE(Blocks.CONCRETE.cyan()),
	GRAY_CONCRETE(Blocks.CONCRETE.gray()),
	// Wool
	PINK_WOOL(Blocks.WOOL.pink()),
	BLUE_WOOL(Blocks.WOOL.blue()),
	YELLOW_WOOL(Blocks.WOOL.yellow()),
	RED_WOOL(Blocks.WOOL.red()),
	GREEN_WOOL(Blocks.WOOL.green()),
	WHITE_WOOL(Blocks.WOOL.white()),
	PURPLE_WOOL(Blocks.WOOL.purple()),
	GRAY_WOOL(Blocks.WOOL.gray()),
	// Terracotta
	YELLOW_TERRACOTTA(Blocks.DYED_TERRACOTTA.yellow()),
	CYAN_TERRACOTTA(Blocks.DYED_TERRACOTTA.cyan()),
	ORANGE_TERRACOTTA(Blocks.DYED_TERRACOTTA.orange()),
	RED_TERRACOTTA(Blocks.DYED_TERRACOTTA.red()),
	LIGHT_BLUE_TERRACOTTA(Blocks.DYED_TERRACOTTA.lightBlue()),
	LIME_TERRACOTTA(Blocks.DYED_TERRACOTTA.lime()),
	WHITE_TERRACOTTA(Blocks.DYED_TERRACOTTA.white()),
	BROWN_TERRACOTTA(Blocks.DYED_TERRACOTTA.brown()),
	// Ore blocks (cosmetic only: Board Cells drop nothing). Lapis block is shared with Builder.
	REDSTONE_BLOCK(Blocks.REDSTONE_BLOCK),
	DIAMOND_BLOCK(Blocks.DIAMOND_BLOCK),
	GOLD_BLOCK(Blocks.GOLD_BLOCK),
	EMERALD_BLOCK(Blocks.EMERALD_BLOCK),
	COPPER_BLOCK(Blocks.COPPER_BLOCK.weathering().unaffected()),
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
