package blockfall.fabric.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Board Cell looks like. Each value borrows a vanilla block's model, so a cell looks like
 * that block but is still a Board Cell: it drops nothing and only the game can place or remove it.
 * Themes ({@link blockfall.fabric.game.BlockTheme}) pick which of these each shape uses.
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
	// Ores (cosmetic only: Board Cells drop nothing)
	COAL_ORE(Blocks.COAL_ORE),
	IRON_ORE(Blocks.IRON_ORE),
	COPPER_ORE(Blocks.COPPER_ORE),
	GOLD_ORE(Blocks.GOLD_ORE),
	REDSTONE_ORE(Blocks.REDSTONE_ORE),
	EMERALD_ORE(Blocks.EMERALD_ORE),
	DIAMOND_ORE(Blocks.DIAMOND_ORE),
	COBBLESTONE(Blocks.COBBLESTONE),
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
