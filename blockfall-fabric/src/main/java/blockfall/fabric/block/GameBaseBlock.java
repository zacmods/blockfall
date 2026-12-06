package blockfall.fabric.block;

import blockfall.core.BlockfallGame;
import blockfall.core.Difficulty;
import blockfall.fabric.block.entity.GameBaseBlockEntity;
import blockfall.fabric.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * <p>Right-click: starts a Normal game if none is running (the setup menu replaces this in stage 6),
 * otherwise shows the score.
 */
public class GameBaseBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public GameBaseBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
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
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof GameBaseBlockEntity base) {
			if (base.isRunning()) {
				BlockfallGame game = base.game();
				player.sendOverlayMessage(Component.literal("Score " + game.score() + "   Lines " + game.lines()
						+ "   Level " + game.level()));
			} else {
				Component problem = base.start(serverLevel, Difficulty.NORMAL);
				player.sendOverlayMessage(problem != null ? problem
						: Component.literal("Blockfall started on Normal. Control it with /blockfall."));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
