package com.zacmods.blockfall.fabric.network;

import com.zacmods.blockfall.fabric.Blockfall;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a big on-screen message. {@code style} is one of {@link #COUNTDOWN} (huge, centre),
 * {@link #GO} (huge, centre, green), {@link #POPUP} (large, above centre) or {@link #INFO} (smaller,
 * below the pop-ups, longer).
 */
public record BigMessagePayload(String text, int style) implements CustomPacketPayload {
	public static final int COUNTDOWN = 0;
	public static final int GO = 1;
	public static final int POPUP = 2;
	public static final int INFO = 3;

	public static final CustomPacketPayload.Type<BigMessagePayload> TYPE =
			new CustomPacketPayload.Type<>(Blockfall.id("big_message"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BigMessagePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, BigMessagePayload::text,
			ByteBufCodecs.VAR_INT, BigMessagePayload::style,
			BigMessagePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
