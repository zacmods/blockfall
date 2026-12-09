package com.zacmods.blockfall.fabric.game;

import com.zacmods.blockfall.core.Cell;
import com.zacmods.blockfall.fabric.block.CellMaterial;

/**
 * Which material each shape (and rubble) uses. To change a theme, swap the materials below (order: I, O,
 * T, S, Z, J, L, rubble); to add one, add a line here. New looks go in {@link CellMaterial}. No theme gives a shape its familiar color from other
 * falling-block games (cyan I, yellow O, purple T, green S, red Z, blue J, orange L).
 */
public enum BlockTheme {
	//         I                                O                                   T                               S                                  Z                                      J                               L                               rubble
	BUILDER("Builder", CellMaterial.BRICKS, CellMaterial.PRISMARINE_BRICKS, CellMaterial.OAK_PLANKS, CellMaterial.PURPUR_BLOCK,
			CellMaterial.LAPIS_BLOCK, CellMaterial.HONEYCOMB_BLOCK, CellMaterial.QUARTZ_BLOCK, CellMaterial.COBBLED_DEEPSLATE),
	CONCRETE("Concrete", CellMaterial.RED_CONCRETE, CellMaterial.LIGHT_BLUE_CONCRETE, CellMaterial.LIME_CONCRETE,
			CellMaterial.ORANGE_CONCRETE, CellMaterial.YELLOW_CONCRETE, CellMaterial.MAGENTA_CONCRETE, CellMaterial.CYAN_CONCRETE,
			CellMaterial.GRAY_CONCRETE),
	WOOL("Wool", CellMaterial.PINK_WOOL, CellMaterial.BLUE_WOOL, CellMaterial.YELLOW_WOOL, CellMaterial.RED_WOOL,
			CellMaterial.GREEN_WOOL, CellMaterial.WHITE_WOOL, CellMaterial.PURPLE_WOOL, CellMaterial.GRAY_WOOL),
	TERRACOTTA("Terracotta", CellMaterial.YELLOW_TERRACOTTA, CellMaterial.CYAN_TERRACOTTA, CellMaterial.ORANGE_TERRACOTTA,
			CellMaterial.RED_TERRACOTTA, CellMaterial.LIGHT_BLUE_TERRACOTTA, CellMaterial.LIME_TERRACOTTA,
			CellMaterial.WHITE_TERRACOTTA, CellMaterial.BROWN_TERRACOTTA),
	ORES("Ore blocks", CellMaterial.REDSTONE_BLOCK, CellMaterial.DIAMOND_BLOCK, CellMaterial.GOLD_BLOCK,
			CellMaterial.LAPIS_BLOCK, CellMaterial.EMERALD_BLOCK, CellMaterial.COPPER_BLOCK, CellMaterial.IRON_BLOCK,
			CellMaterial.COAL_BLOCK);

	private final String label;
	private final CellMaterial[] materials; // I, O, T, S, Z, J, L, rubble

	BlockTheme(String label, CellMaterial i, CellMaterial o, CellMaterial t, CellMaterial s, CellMaterial z,
			CellMaterial j, CellMaterial l, CellMaterial rubble) {
		this.label = label;
		this.materials = new CellMaterial[] {i, o, t, s, z, j, l, rubble};
	}

	public String label() {
		return label;
	}

	public CellMaterial material(Cell cell) {
		return switch (cell) {
			case I -> materials[0];
			case O -> materials[1];
			case T -> materials[2];
			case S -> materials[3];
			case Z -> materials[4];
			case J -> materials[5];
			case L -> materials[6];
			case RUBBLE -> materials[7];
			case EMPTY -> throw new IllegalArgumentException("Empty cells have no material");
		};
	}
}
