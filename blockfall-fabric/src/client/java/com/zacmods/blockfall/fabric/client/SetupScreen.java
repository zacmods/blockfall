package com.zacmods.blockfall.fabric.client;

import com.zacmods.blockfall.core.Difficulty;
import com.zacmods.blockfall.fabric.game.BlockTheme;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import com.zacmods.blockfall.fabric.game.FrameStyle;
import com.zacmods.blockfall.fabric.network.ApplySetupPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * The Game Base's setup menu: difficulty, frame style, block theme and landing marker, then Start.
 * Start sends the choices to the server, which checks them, builds the board and waits for the
 * first game key. Cancel changes nothing.
 */
public class SetupScreen extends Screen {
	private static final int BUTTON_WIDTH = 200;
	private static final int ROW = 24;

	private final BlockPos pos;
	private final BoardSettings initial;
	private CycleButton<Difficulty> difficulty;
	private CycleButton<FrameStyle> frame;
	private CycleButton<BlockTheme> theme;
	private CycleButton<Boolean> marker;
	private int top;

	public SetupScreen(BlockPos pos, BoardSettings initial) {
		super(Component.literal("Blockfall"));
		this.pos = pos;
		this.initial = initial;
	}

	@Override
	protected void init() {
		int x = width / 2 - BUTTON_WIDTH / 2;
		top = height / 2 - 70;

		difficulty = addRenderableWidget(CycleButton
				.builder((Difficulty d) -> Component.literal(BoardSettings.difficultyLabel(d)), initial.difficulty())
				.withValues(Difficulty.values())
				.create(x, top, BUTTON_WIDTH, 20, Component.literal("Difficulty")));
		frame = addRenderableWidget(CycleButton
				.builder((FrameStyle f) -> Component.literal(f.label()), initial.frame())
				.withValues(FrameStyle.values())
				.create(x, top + ROW, BUTTON_WIDTH, 20, Component.literal("Frame")));
		theme = addRenderableWidget(CycleButton
				.builder((BlockTheme t) -> Component.literal(t.label()), initial.theme())
				.withValues(BlockTheme.values())
				.create(x, top + 2 * ROW, BUTTON_WIDTH, 20, Component.literal("Theme")));
		marker = addRenderableWidget(CycleButton
				.onOffBuilder(initial.landingMarker())
				.create(x, top + 3 * ROW, BUTTON_WIDTH, 20, Component.literal("Landing marker")));

		addRenderableWidget(Button.builder(Component.literal("Start"), b -> {
			ClientPlayNetworking.send(new ApplySetupPayload(pos, chosen(), true));
			onClose();
		}).bounds(x, top + 5 * ROW, BUTTON_WIDTH / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
				.bounds(x + BUTTON_WIDTH / 2 + 2, top + 5 * ROW, BUTTON_WIDTH / 2 - 2, 20).build());
	}

	private BoardSettings chosen() {
		return new BoardSettings(difficulty.getValue(), frame.getValue(), theme.getValue(), marker.getValue());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, top - 20, 0xFFFFFFFF);
		graphics.centeredText(font, Component.literal("After Start, get into position and press a game key."),
				width / 2, top + 4 * ROW + 6, 0xFFA0A0A0);
	}
}
