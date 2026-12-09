package com.zacmods.blockfall.fabric.item;

import com.zacmods.blockfall.fabric.block.GameBaseBlock;
import com.zacmods.blockfall.fabric.block.ModBlocks;
import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * The Remote. Linking and starting happen in {@link GameBaseBlock#useItemOn}. Minecraft skips the
 * block's own handling when a player sneaks with an item in hand, so sneak + right-click on a Game
 * Base (stop the game, then put the board away) is handled here instead.
 */
public class RemoteItem extends Item {
	public RemoteItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isSecondaryUseActive()
				|| !context.getLevel().getBlockState(context.getClickedPos()).is(ModBlocks.GAME_BASE)) {
			return InteractionResult.PASS;
		}
		if (context.getLevel() instanceof ServerLevel level
				&& level.getBlockEntity(context.getClickedPos()) instanceof GameBaseBlockEntity base) {
			GameBaseBlock.stopOrPutAway(level, base, player);
		}
		return InteractionResult.SUCCESS;
	}
}
