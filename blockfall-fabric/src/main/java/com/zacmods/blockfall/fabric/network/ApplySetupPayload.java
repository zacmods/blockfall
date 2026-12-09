package com.zacmods.blockfall.fabric.network;

import com.zacmods.blockfall.fabric.Blockfall;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the setup menu's choices for the Game Base at {@code pos}; {@code start} if Start was pressed. */
public record ApplySetupPayload(BlockPos pos, BoardSettings settings, boolean start) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ApplySetupPayload> TYPE =
			new CustomPacketPayload.Type<>(Blockfall.id("apply_setup"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ApplySetupPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, ApplySetupPayload::pos,
			BoardSettings.STREAM_CODEC, ApplySetupPayload::settings,
			ByteBufCodecs.BOOL, ApplySetupPayload::start,
			ApplySetupPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
