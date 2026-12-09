package com.zacmods.blockfall.fabric.game;

import com.zacmods.blockfall.core.Difficulty;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A Game Base's setup-menu choices. Saved with the base. */
public record BoardSettings(Difficulty difficulty, FrameStyle frame, BlockTheme theme, boolean landingMarker) {
	public static final BoardSettings DEFAULT =
			new BoardSettings(Difficulty.NORMAL, FrameStyle.FULL, BlockTheme.BUILDER, false);

	/** Sent as enum ordinals; anything out of range falls back to the default. */
	public static final StreamCodec<ByteBuf, BoardSettings> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, s -> s.difficulty().ordinal(),
			ByteBufCodecs.VAR_INT, s -> s.frame().ordinal(),
			ByteBufCodecs.VAR_INT, s -> s.theme().ordinal(),
			ByteBufCodecs.BOOL, BoardSettings::landingMarker,
			(d, f, t, m) -> new BoardSettings(
					pick(Difficulty.values(), d, DEFAULT.difficulty()),
					pick(FrameStyle.values(), f, DEFAULT.frame()),
					pick(BlockTheme.values(), t, DEFAULT.theme()),
					m)
	);

	public BoardSettings withDifficulty(Difficulty newDifficulty) {
		return new BoardSettings(newDifficulty, frame, theme, landingMarker);
	}

	public BoardSettings withLandingMarker(boolean on) {
		return new BoardSettings(difficulty, frame, theme, on);
	}

	public void save(ValueOutput output) {
		output.putString("difficulty", difficulty.name());
		output.putString("frame", frame.name());
		output.putString("theme", theme.name());
		output.putBoolean("landing_marker", landingMarker);
	}

	public static BoardSettings load(ValueInput input) {
		return new BoardSettings(
				byName(Difficulty.class, input.getStringOr("difficulty", ""), DEFAULT.difficulty()),
				byName(FrameStyle.class, input.getStringOr("frame", ""), DEFAULT.frame()),
				byName(BlockTheme.class, input.getStringOr("theme", ""), DEFAULT.theme()),
				input.getBooleanOr("landing_marker", DEFAULT.landingMarker()));
	}

	public static String difficultyLabel(Difficulty d) {
		String name = d.name().charAt(0) + d.name().substring(1).toLowerCase();
		return name + " (10 × " + d.height() + ")";
	}

	private static <E> E pick(E[] values, int ordinal, E fallback) {
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : fallback;
	}

	private static <E extends Enum<E>> E byName(Class<E> type, String name, E fallback) {
		try {
			return Enum.valueOf(type, name);
		} catch (IllegalArgumentException e) {
			return fallback;
		}
	}
}
