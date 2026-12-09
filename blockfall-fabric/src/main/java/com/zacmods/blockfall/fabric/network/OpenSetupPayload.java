package com.zacmods.blockfall.fabric.network;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: open the setup menu for the Game Base at {@code pos}, showing its current settings. */
public record OpenSetupPayload(BlockPos pos, BoardSettings settings) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenSetupPayload> TYPE =
			new CustomPacketPayload.Type<>(Blockfall.id("open_setup"));

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenSetupPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenSetupPayload::pos,
			BoardSettings.STREAM_CODEC, OpenSetupPayload::settings,
			OpenSetupPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
