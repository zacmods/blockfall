package com.zacmods.blockfall.fabric.client;

import com.zacmods.blockfall.core.Input;
import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.item.ModItems;
import com.zacmods.blockfall.fabric.network.RemoteActionPayload;
import com.zacmods.blockfall.fabric.network.RemoteInputPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Remote's controls on the client. They only act while a Remote is in the main hand and no
 * menu is open; otherwise every key does what it normally does.
 *
 * <p>The client only reports keys going down and up. Holding left or right repeats on the server,
 * so the game plays the same for everyone and can't be sped up from the client.
 *
 * <p>Left click always turns the shape. Right click hard-drops it, except when aiming at a Game
 * Base, where it links the Remote. Both are read here, before vanilla handles them, so they never
 * break, hit or use anything ({@code RemoteControl} blocks the rest).
 */
public final class RemoteKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Blockfall.id("controls"));

	// Every key uses InputConstants rather than raw key numbers (26.3 and later read input through SDL).
	private static final KeyMapping LEFT = key("left", InputConstants.KEY_LEFT);
	private static final KeyMapping RIGHT = key("right", InputConstants.KEY_RIGHT);
	private static final KeyMapping SOFT_DROP = key("soft_drop", InputConstants.KEY_DOWN);
	private static final KeyMapping ROTATE = key("rotate", InputConstants.KEY_UP);
	private static final KeyMapping ROTATE_BACK = key("rotate_back", InputConstants.UNKNOWN.getValue());
	private static final KeyMapping HARD_DROP = key("hard_drop", InputConstants.UNKNOWN.getValue());
	/** Pause or carry on from anywhere in range; with Sneak, stop a paused game. */
	private static final KeyMapping PAUSE = key("pause", InputConstants.KEY_BACKSPACE);

	private static final KeyMapping[] HELD_KEYS = {LEFT, RIGHT, SOFT_DROP};
	private static final Input[] HELD_INPUTS = {Input.LEFT, Input.RIGHT, Input.SOFT_DROP};
	private static final boolean[] sentDown = new boolean[HELD_KEYS.length];

	private RemoteKeys() {
	}

	private static KeyMapping key(String name, int keyCode) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blockfall." + name, InputConstants.Type.KEYBOARD, keyCode, CATEGORY));
	}

	public static void initialize() {
		// Start of the tick: before vanilla reads attack and use, so the Remote gets the clicks first.
		ClientTickEvents.START_CLIENT_TICK.register(RemoteKeys::onTick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Blockfall.id("remote_hint"), RemoteKeys::extractHint);
	}

	/**
	 * A small, always-there reminder in the bottom-right corner while a Remote is in hand: how to pause
	 * and stop, using whatever keys the player has bound. An unlinked Remote says how to link it.
	 */
	private static void extractHint(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !player.getMainHandItem().is(ModItems.REMOTE)) {
			return;
		}
		String pauseKey = PAUSE.getTranslatedKeyMessage().getString();
		String[] lines = player.getMainHandItem().get(ModItems.REMOTE_LINK) == null
				? new String[] {"Right-click a Game Base to link this Remote"}
				: new String[] {"Pause / continue: " + pauseKey, "Stop: Sneak + " + pauseKey + " (while paused)"};
		Font font = mc.font;
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, font.width(line));
		}
		int pad = 4;
		int lineHeight = font.lineHeight + 2;
		int right = graphics.guiWidth() - 6;
		int bottom = graphics.guiHeight() - 6;
		int top = bottom - lines.length * lineHeight - pad;
		int left = right - width - pad * 2;
		graphics.fill(left, top, right, bottom, 0x80000000);
		for (int i = 0; i < lines.length; i++) {
			graphics.text(font, lines[i], left + pad, top + pad / 2 + 1 + i * lineHeight, 0xFFE0E0E0, false);
		}
	}

	private static void onTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		boolean active = player != null
				&& mc.mouseHandler.isMouseGrabbed()
				&& player.getMainHandItem().is(ModItems.REMOTE)
				&& ClientPlayNetworking.canSend(RemoteInputPayload.TYPE);

		if (!active) {
			releaseHeld();
			// Throw away presses made while the Remote wasn't active, so they don't fire later.
			for (KeyMapping k : new KeyMapping[] {LEFT, RIGHT, SOFT_DROP, ROTATE, ROTATE_BACK, HARD_DROP, PAUSE}) {
				while (k.consumeClick()) {
					// discard
				}
			}
			return;
		}

		for (int i = 0; i < HELD_KEYS.length; i++) {
			boolean clicked = false;
			while (HELD_KEYS[i].consumeClick()) {
				clicked = true;
			}
			boolean down = HELD_KEYS[i].isDown();
			if ((clicked || down) && !sentDown[i]) {
				send(HELD_INPUTS[i], true);
				sentDown[i] = true;
			}
			// A tap shorter than a tick sends down and up together; the server still moves once.
			if (!down && sentDown[i]) {
				send(HELD_INPUTS[i], false);
				sentDown[i] = false;
			}
		}

		while (ROTATE.consumeClick()) {
			send(Input.ROTATE_CW, true);
		}
		while (ROTATE_BACK.consumeClick()) {
			send(Input.ROTATE_CCW, true);
		}
		while (HARD_DROP.consumeClick()) {
			send(Input.HARD_DROP, true);
		}
		while (PAUSE.consumeClick()) {
			ClientPlayNetworking.send(new RemoteActionPayload(
					player.isShiftKeyDown() ? RemoteActionPayload.STOP : RemoteActionPayload.PAUSE));
		}
		while (mc.options.keyAttack.consumeClick()) {
			send(Input.ROTATE_CW, true);
		}
		if (!aimingAtGameBase(mc)) {
			while (mc.options.keyUse.consumeClick()) {
				send(Input.HARD_DROP, true);
			}
		}
	}

	private static boolean aimingAtGameBase(Minecraft mc) {
		return mc.level != null
				&& mc.hitResult instanceof BlockHitResult hit
				&& hit.getType() == HitResult.Type.BLOCK
				&& mc.level.getBlockState(hit.getBlockPos()).is(ModBlocks.GAME_BASE);
	}

	private static void releaseHeld() {
		for (int i = 0; i < HELD_KEYS.length; i++) {
			if (sentDown[i]) {
				if (ClientPlayNetworking.canSend(RemoteInputPayload.TYPE)) {
					send(HELD_INPUTS[i], false);
				}
				sentDown[i] = false;
			}
		}
	}

	private static void send(Input input, boolean pressed) {
		ClientPlayNetworking.send(new RemoteInputPayload(input.ordinal(), pressed));
	}
}
