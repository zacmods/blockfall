package com.zacmods.blockfall.fabric.client;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.network.BigMessagePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/**
 * Big on-screen text. The countdown is huge (about ten times normal text) in the middle of the screen,
 * because when it starts it's the whole focus; game pop-ups are large, above the middle; information
 * is a little smaller, below them. Each pops in, holds, and fades out.
 */
public final class BigMessages {
	private record Shown(String text, float scale, int rgb, long startMs, int durationMs, float yFraction) {
	}

	/** One slot per kind, so a pop-up never hides the countdown. */
	private static Shown countdown;
	private static Shown popup;
	private static Shown info;

	private static final int FADE_MS = 250;
	private static final int POP_IN_MS = 120;

	private BigMessages() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(BigMessagePayload.TYPE, (payload, context) -> show(payload));
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Blockfall.id("big_messages"), BigMessages::extract);
	}

	private static void show(BigMessagePayload payload) {
		long now = Util.getMillis();
		switch (payload.style()) {
			case BigMessagePayload.COUNTDOWN -> countdown = new Shown(payload.text(), 10f, 0xFFD84A, now, 1000, 0.5f);
			case BigMessagePayload.GO -> countdown = new Shown(payload.text(), 10f, 0x55FF55, now, 1100, 0.5f);
			case BigMessagePayload.POPUP -> popup = new Shown(payload.text(), 4f, 0xFFFFFF, now, 1400, 0.28f);
			default -> info = new Shown(payload.text(), 2.5f, 0xFFFFFF, now, 3500, 0.72f);
		}
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		long now = Util.getMillis();
		countdown = draw(graphics, countdown, now);
		popup = draw(graphics, popup, now);
		info = draw(graphics, info, now);
	}

	/** Draws one message; returns null once it has finished. */
	private static Shown draw(GuiGraphicsExtractor graphics, Shown shown, long now) {
		if (shown == null) {
			return null;
		}
		long age = now - shown.startMs();
		if (age >= shown.durationMs()) {
			return null;
		}
		Font font = Minecraft.getInstance().font;
		int textWidth = Math.max(1, font.width(shown.text()));
		// As big as asked, but never wider than 90% of the screen or taller than 45% of it.
		float scale = Math.min(shown.scale(), Math.min(graphics.guiWidth() * 0.9f / textWidth,
				graphics.guiHeight() * 0.45f / font.lineHeight));
		if (age < POP_IN_MS) {
			scale *= 0.6f + 0.4f * age / POP_IN_MS;
		}
		float alpha = 1f;
		long left = shown.durationMs() - age;
		if (left < FADE_MS) {
			alpha = Math.max(0.05f, (float) left / FADE_MS);
		}
		int color = ((int) (alpha * 255) << 24) | shown.rgb();

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(graphics.guiWidth() / 2f, graphics.guiHeight() * shown.yFraction());
		pose.scale(scale, scale);
		graphics.text(font, shown.text(), -textWidth / 2, -font.lineHeight / 2, color, true);
		pose.popMatrix();
		return shown;
	}
}
