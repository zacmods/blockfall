package com.zacmods.blockfall.fabric.command;

import com.zacmods.blockfall.core.BlockfallGame;
import com.zacmods.blockfall.core.Difficulty;
import com.zacmods.blockfall.core.Input;
import com.zacmods.blockfall.fabric.block.entity.GameBaseBlockEntity;
import com.zacmods.blockfall.fabric.game.BoardSettings;
import com.zacmods.blockfall.fabric.game.LoadedBases;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

/**
 * Operator controls. Each command acts on the Game Base nearest the player, within 64 blocks. The
 * Remote is the real way to play; these are for operators looking after boards on a shared world, so
 * other players can't stop or steer someone else's game from chat.
 *
 * <pre>
 * /blockfall start [easy|normal|hard]
 * /blockfall stop | pause | resume | status | marker on|off
 * /blockfall left | right | down | rotate | rotateback | drop
 * </pre>
 */
public final class BlockfallCommands {
	private BlockfallCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("blockfall")
						.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
						.then(Commands.literal("start")
								.executes(c -> start(c, null))
								.then(Commands.literal("easy").executes(c -> start(c, Difficulty.EASY)))
								.then(Commands.literal("normal").executes(c -> start(c, Difficulty.NORMAL)))
								.then(Commands.literal("hard").executes(c -> start(c, Difficulty.HARD))))
						.then(Commands.literal("stop").executes(c -> withBase(c, base -> {
							base.stop();
							return "Game stopped.";
						})))
						.then(Commands.literal("pause").executes(c -> withBase(c, base -> {
							base.setPaused(true);
							return "Paused.";
						})))
						.then(Commands.literal("resume").executes(c -> withBase(c, base -> {
							base.setPaused(false);
							return "Carrying on after the countdown.";
						})))
						.then(Commands.literal("status").executes(c -> withBase(c, BlockfallCommands::status)))
						.then(Commands.literal("marker")
								.then(Commands.literal("on").executes(c -> withBase(c, base -> {
									base.setLandingMarker(true);
									return "Landing marker on.";
								})))
								.then(Commands.literal("off").executes(c -> withBase(c, base -> {
									base.setLandingMarker(false);
									return "Landing marker off.";
								}))))
						.then(control("left", Input.LEFT))
						.then(control("right", Input.RIGHT))
						.then(control("down", Input.SOFT_DROP))
						.then(control("rotate", Input.ROTATE_CW))
						.then(control("rotateback", Input.ROTATE_CCW))
						.then(control("drop", Input.HARD_DROP))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> control(String name, Input input) {
		return Commands.literal(name).executes(c -> {
			ServerPlayer player = c.getSource().getPlayerOrException();
			return withBase(c, base -> {
				base.tap(input, player);
				return null; // no chat spam for moves
			});
		});
	}

	/** {@code difficulty} null means the base's saved setting. */
	private static int start(CommandContext<CommandSourceStack> context, Difficulty difficulty)
			throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		Optional<GameBaseBlockEntity> base = LoadedBases.nearest(player);
		if (base.isEmpty()) {
			context.getSource().sendFailure(Component.literal("No Game Base within "
					+ GameBaseBlockEntity.RANGE + " blocks."));
			return 0;
		}
		ServerLevel level = (ServerLevel) player.level();
		Component problem = difficulty == null ? base.get().prepare(level) : base.get().start(level, difficulty);
		if (problem != null) {
			context.getSource().sendFailure(problem);
			return 0;
		}
		String name = BoardSettings.difficultyLabel(base.get().settings().difficulty());
		context.getSource().sendSuccess(() -> Component.literal("Board ready on " + name
				+ ". Press a game key with the Remote (or any move command) to start."), false);
		return Command.SINGLE_SUCCESS;
	}

	private static String status(GameBaseBlockEntity base) {
		BlockfallGame game = base.game();
		if (game == null || game.isOver()) {
			return "No game running.";
		}
		return "Score " + game.score() + ", lines " + game.lines() + ", level " + game.level()
				+ (game.isPaused() ? " (paused)" : "") + ".";
	}

	private interface BaseAction {
		/** Returns a message for the player, or null for none. */
		String run(GameBaseBlockEntity base);
	}

	private static int withBase(CommandContext<CommandSourceStack> context, BaseAction action)
			throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		Optional<GameBaseBlockEntity> base = LoadedBases.nearest(player);
		if (base.isEmpty()) {
			context.getSource().sendFailure(Component.literal("No Game Base within "
					+ GameBaseBlockEntity.RANGE + " blocks."));
			return 0;
		}
		String message = action.run(base.get());
		if (message != null) {
			context.getSource().sendSuccess(() -> Component.literal(message), false);
		}
		return Command.SINGLE_SUCCESS;
	}
}
