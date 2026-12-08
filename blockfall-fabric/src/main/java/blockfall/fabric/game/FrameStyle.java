package blockfall.fabric.game;

import blockfall.fabric.block.FrameBlock;

/**
 * How the board's frame is drawn. The space it needs is the same for every style. Solid styles use
 * Frame blocks; Light beams and Base only's edges are full-bright display entities, drawn by
 * {@link BoardVisuals}.
 */
public enum FrameStyle {
	/** Metal frame blocks: bottom row and both side columns, open at the top. */
	FULL("Metal frame"),
	/** The same shape in copper. */
	COPPER("Copper frame"),
	/** Glowing glass columns, nearly a block wide, that stop at the top of the board; a glowing glass base. */
	BEAMS("Light beams"),
	/** Metal bottom row only; a thin glowing line marks each side edge. */
	BASE_ONLY("Base only"),
	/** No frame at all, for builders who make their own. */
	INVISIBLE("Invisible");

	private final String label;

	FrameStyle(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

	/** The Frame block look for this style, or null if it uses no Frame blocks at all. */
	public FrameBlock.Look blockLook() {
		return switch (this) {
			case FULL, BASE_ONLY -> FrameBlock.Look.METAL;
			case COPPER -> FrameBlock.Look.COPPER;
			case BEAMS, INVISIBLE -> null;
		};
	}

	/** True if the side columns are Frame blocks (otherwise only the bottom row, or nothing). */
	public boolean solidSides() {
		return this == FULL || this == COPPER;
	}
}
