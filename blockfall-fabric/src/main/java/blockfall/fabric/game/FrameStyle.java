package blockfall.fabric.game;

import blockfall.fabric.block.FrameBlock;

/**
 * How the board's frame is drawn: a bottom row and two side columns, open at the top. The space it
 * needs is the same for every style. Frame blocks give it its shape (some looks are invisible);
 * {@link BoardVisuals} adds the display-entity parts of the Glass, Light beams and Base only styles.
 */
public enum FrameStyle {
	/** Metal Frame blocks on all three sides. */
	FULL("Metal frame"),
	/** Copper on all three sides. */
	COPPER("Copper frame"),
	/** Clear glass on all three sides (glass displays over invisible Frame blocks). */
	GLASS("Glass frame"),
	/** Lit beams for sides (invisible light-giving Frame blocks inside glowing beams) on a metal base. */
	BEAMS("Light beams"),
	/** Metal base only; a thin glowing line marks each side edge. */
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

	/** The Frame block look at a frame position (bottom row or side column), or null for none there. */
	public FrameBlock.Look lookAt(boolean bottomRow) {
		return switch (this) {
			case FULL -> FrameBlock.Look.METAL;
			case COPPER -> FrameBlock.Look.COPPER;
			case GLASS -> FrameBlock.Look.HIDDEN;
			case BEAMS -> bottomRow ? FrameBlock.Look.METAL : FrameBlock.Look.LIGHT;
			case BASE_ONLY -> bottomRow ? FrameBlock.Look.METAL : null;
			case INVISIBLE -> null;
		};
	}
}
