package blockfall.fabric.block;

import blockfall.core.Cell;
import net.minecraft.util.StringRepresentable;

/**
 * What a Board Cell looks like. Each value borrows a vanilla block's model, so a cell looks like
 * that block but is still a Board Cell: it drops nothing and only the game can place or remove it.
 */
public enum CellMaterial implements StringRepresentable {
	BRICKS("bricks"),
	PRISMARINE_BRICKS("prismarine_bricks"),
	OAK_PLANKS("oak_planks"),
	PURPUR_BLOCK("purpur_block"),
	LAPIS_BLOCK("lapis_block"),
	HONEYCOMB_BLOCK("honeycomb_block"),
	QUARTZ_BLOCK("quartz_block"),
	COBBLED_DEEPSLATE("cobbled_deepslate"),
	/** Rows being cleared flash with this for a moment. */
	SEA_LANTERN("sea_lantern");

	private final String name;

	CellMaterial(String name) {
		this.name = name;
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
