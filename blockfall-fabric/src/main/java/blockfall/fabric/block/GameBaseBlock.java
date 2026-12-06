package blockfall.fabric.block;

import blockfall.core.Difficulty;
import blockfall.core.GameSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The one block the player places. Stage 1 placeholder: it remembers which way the player was
 * facing and answers a right-click. Building the board comes in stage 3, the setup menu in stage 6.
 *
 * <p>FACING is the direction the player was looking when placing it. The board will stand across
 * that direction, so the board's left-to-right runs toward {@code FACING.getClockWise()}, which is
 * the player's right.
 */
public class GameBaseBlock extends Block {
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
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (!level.isClientSide()) {
			// Reading a preset from blockfall-core also proves the game logic is packed in the mod.
			Difficulty preset = Difficulty.NORMAL;
			Direction facing = state.getValue(FACING);
			player.sendOverlayMessage(Component.translatable(
					"message.blockfall.game_base.placeholder",
					Component.translatable("message.blockfall.direction." + facing.getSerializedName()),
					GameSettings.WIDTH,
					preset.height()));
		}
		return InteractionResult.SUCCESS;
	}
}
