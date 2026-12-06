package blockfall.fabric.block;

import blockfall.core.Cell;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Board Cell looks like. Each value borrows a vanilla block's model, so a cell looks like
 * that block but is still a Board Cell: it drops nothing and only the game can place or remove it.
 */
public enum CellMaterial implements StringRepresentable {
	BRICKS("bricks", Blocks.BRICKS),
	PRISMARINE_BRICKS("prismarine_bricks", Blocks.PRISMARINE_BRICKS),
	OAK_PLANKS("oak_planks", Blocks.OAK_PLANKS),
	PURPUR_BLOCK("purpur_block", Blocks.PURPUR_BLOCK),
	LAPIS_BLOCK("lapis_block", Blocks.LAPIS_BLOCK),
	HONEYCOMB_BLOCK("honeycomb_block", Blocks.HONEYCOMB_BLOCK),
	QUARTZ_BLOCK("quartz_block", Blocks.QUARTZ_BLOCK),
	COBBLED_DEEPSLATE("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE),
	/** Rows being cleared flash with this for a moment. */
	SEA_LANTERN("sea_lantern", Blocks.SEA_LANTERN);

	private final String name;
	private final Block look;

	CellMaterial(String name, Block look) {
		this.name = name;
		this.look = look;
	}

	/**
	 * The vanilla block this material looks like. Used for the falling shape's display entities and
	 * for break particles, which then look right even to players without the mod's textures.
	 */
	public BlockState vanillaLook() {
		return look.defaultBlockState();
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/**
	 * The Builder theme (the default). No shape gets its familiar color from other falling-block
	 * games. Other themes come with the setup menu in stage 6.
	 */
	public static CellMaterial builderTheme(Cell cell) {
		return switch (cell) {
			case I -> BRICKS;
			case O -> PRISMARINE_BRICKS;
			case T -> OAK_PLANKS;
			case S -> PURPUR_BLOCK;
			case Z -> LAPIS_BLOCK;
			case J -> HONEYCOMB_BLOCK;
			case L -> QUARTZ_BLOCK;
			case RUBBLE -> COBBLED_DEEPSLATE;
			case EMPTY -> throw new IllegalArgumentException("Empty cells have no material");
		};
	}
}
