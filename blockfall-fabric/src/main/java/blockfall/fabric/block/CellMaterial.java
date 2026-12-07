package blockfall.fabric.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Board Cell looks like. Each value borrows a vanilla block's model, so a cell looks like
 * that block but is still a Board Cell: it drops nothing and only the game can place or remove it.
 * Themes ({@link blockfall.fabric.game.BlockTheme}) pick which of these each shape uses. In 26.3, dyed
 * blocks come in color collections ({@code Blocks.WOOL.pink()}); their ids, and so their models, are
 * still the familiar ones ({@code minecraft:pink_wool}).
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
