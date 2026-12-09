package com.zacmods.blockfall.fabric.item;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;

/** Which Game Base a Remote controls: its dimension and position, like a lodestone compass. */
public record RemoteLink(GlobalPos target) implements TooltipProvider {
	public static final Codec<RemoteLink> CODEC = GlobalPos.CODEC.xmap(RemoteLink::new, RemoteLink::target);
	public static final StreamCodec<ByteBuf, RemoteLink> STREAM_CODEC =
			GlobalPos.STREAM_CODEC.map(RemoteLink::new, RemoteLink::target);

	@Override
	public void addToTooltip(TooltipContext context, Consumer<Component> lines, TooltipFlag flag,
			DataComponentGetter components) {
		BlockPos p = target.pos();
		lines.accept(Component.translatable("item.blockfall.remote.linked", p.getX(), p.getY(), p.getZ())
				.withStyle(ChatFormatting.GRAY));
	}
}
