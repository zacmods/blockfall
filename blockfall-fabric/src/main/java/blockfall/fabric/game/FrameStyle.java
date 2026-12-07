package blockfall.fabric.game;

/** How the board's frame is drawn. The space it needs is the same for every style. */
public enum FrameStyle {
	/** Bottom row and both side columns, open at the top. */
	FULL("Full frame"),
	/** Bottom row only; the side walls are marked with faint particles. */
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
}
