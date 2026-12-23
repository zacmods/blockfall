package com.zacmods.blockfall.fabric.block;

import com.zacmods.blockfall.fabric.network.Popups;
import com.zacmods.blockfall.core.BlockfallGame;
import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import com.zacmods.blockfall.fabric.block.entity.ModBlockEntities;
import com.zacmods.blockfall.fabric.item.ModComponents;
import com.zacmods.blockfall.fabric.item.ModItems;
import com.zacmods.blockfall.fabric.item.RemoteLink;
import com.zacmods.blockfall.fabric.network.SetupNetworking;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The one block the player places. It owns a {@link GameBaseBlockEntity} that builds the board and
 * runs the game.
 *
 * <p>FACING is the direction the player was looking when placing it. The board stands one block
 * beyond the base in that direction, across the player's view, so its left-to-right runs toward
 * {@code FACING.getClockWise()}, the player's right.
 *
 * <p>Right-click with a Remote: links it to this base; once linked, opens the setup menu (or shows the
 * score while a game is running). Right-click with an empty hand: the same, without linking.
 * Sneak + right-click (empty hand or Remote): stops the game; again, puts the board away.
 */
public class GameBaseBlock extends BaseEntityBlock {
	/** Before 26.3, every BaseEntityBlock has to supply a codec. */
	public static final MapCodec<GameBaseBlock> CODEC = simpleCodec(GameBaseBlock::new);

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public GameBaseBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GameBaseBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		return createTickerHelper(type, ModBlockEntities.GAME_BASE, GameBaseBlockEntity::serverTick);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (!stack.is(ModItems.REMOTE)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GameBaseBlockEntity base) {
			GlobalPos here = GlobalPos.of(level.dimension(), pos);
			RemoteLink link = stack.get(ModComponents.REMOTE_LINK);
			if (link == null || !link.target().equals(here)) {
				stack.set(ModComponents.REMOTE_LINK, new RemoteLink(here));
				stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				Popups.info(player, Component.literal("Remote linked to this Game Base. Right-click again to set up a game."));
			} else {
				startOrShowScore(serverLevel, base, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GameBaseBlockEntity base) {
			if (player.isSecondaryUseActive()) {
				stopOrPutAway(serverLevel, base, player);
			} else {
				startOrShowScore(serverLevel, base, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Sneak + right-click (empty hand, or with a Remote via {@code RemoteItem}): stops a running game;
	 * with no game running, takes the frame down too.
	 */
	public static void stopOrPutAway(ServerLevel level, GameBaseBlockEntity base, Player player) {
		if (base.isReady()) {
			base.stop();
			Popups.info(player, Component.literal("Start cancelled. Sneak and right-click again to put the board away."));
		} else if (base.isRunning()) {
			base.stop();
			Popups.info(player, Component.literal("Game stopped. Sneak and right-click again to put the board away."));
		} else if (base.hasBoard()) {
			base.putAway(level);
			Popups.info(player, Component.literal("Board put away."));
		} else {
			Popups.info(player, Component.literal("No game or board to put away."));
		}
	}

	private static void startOrShowScore(ServerLevel level, GameBaseBlockEntity base, Player player) {
		if (base.isRunning()) {
			BlockfallGame game = base.game();
			Popups.info(player, Component.literal("Score " + game.score() + "   Lines " + game.lines()
					+ "   Level " + game.level()));
		} else if (player instanceof ServerPlayer serverPlayer && SetupNetworking.open(serverPlayer, base)) {
			// The setup menu opened; its Start button makes the board ready.
		} else {
			// No mod on this player's client to show the menu: use the saved settings.
			Component problem = base.prepare(level);
			Popups.info(player, problem != null ? problem
					: Component.literal("Board ready. Get into position, then press a game key with the Remote."));
		}
	}
}
