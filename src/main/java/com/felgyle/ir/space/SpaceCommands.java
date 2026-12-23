package com.felgyle.ir.space;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Complete /space command suite combining bSpace + Multiverse-Core convenience:
 * - /space enter <dimension> (overworld, nether, end, space, or ANY modded dimension ID)
 * - /space back (quickly returns to Space, or previous world if already in Space)
 * - /space list (all available/loaded dimensions on server)
 * - /space help (all commands)
 * - /space about (lime text "Порт плагина bSpace в модовую версию " + orange "by Felgyle")
 */
public final class SpaceCommands {
	private static final int COLOR_LIME = 0x55FF55;
	private static final int COLOR_ORANGE = 0xFF9900;

	private SpaceCommands() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("space")
				.executes(ctx -> sendHelp(ctx.getSource()))
				.then(
					Commands.literal("enter")
						.then(
							Commands.argument("dimension", StringArgumentType.greedyString())
								.suggests((ctx, builder) -> suggestDimensions(ctx.getSource().getServer(), builder))
								.executes(ctx -> executeEnter(ctx.getSource(), StringArgumentType.getString(ctx, "dimension")))
						)
				)
				.then(
					Commands.literal("back")
						.executes(ctx -> executeBack(ctx.getSource()))
				)
				.then(
					Commands.literal("list")
						.executes(ctx -> executeList(ctx.getSource()))
				)
				.then(
					Commands.literal("help")
						.executes(ctx -> sendHelp(ctx.getSource()))
				)
				.then(
					Commands.literal("about")
						.executes(ctx -> executeAbout(ctx.getSource()))
				)
				.then(
					Commands.literal("wipe")
						.executes(ctx -> executeWipe(ctx.getSource()))
				)
		);
		// Exact requested command: /spaces space wipe
		dispatcher.register(
			Commands.literal("spaces")
				.then(
					Commands.literal("space")
						.then(
							Commands.literal("wipe")
								.executes(ctx -> executeWipe(ctx.getSource()))
						)
				)
		);
	}

	private static int executeWipe(final CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		boolean inSpace = player != null && SpaceDimensions.isSpace(player.level());
		boolean ok = SpaceManager.requestWipeSpace(source.getServer(), player);
		if (!ok) {
			source.sendFailure(Component.literal("Не удалось сбросить мир космоса!").withStyle(ChatFormatting.RED));
			return 0;
		}
		if (!inSpace) {
			source.sendSuccess(
				() -> Component.literal("Мир космоса сброшен! Введите /space enter space — стартовая платформа сохранена.").withStyle(ChatFormatting.GREEN),
				true
			);
		}
		return 1;
	}

	private static CompletableFuture<Suggestions> suggestDimensions(final MinecraftServer server, final SuggestionsBuilder builder) {
		String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
		List<String> options = new ArrayList<>();
		options.add("overworld");
		options.add("nether");
		options.add("end");
		options.add("space");
		for (ResourceKey<Level> key : server.levelKeys()) {
			String full = key.identifier().toString();
			if (!options.contains(full)) {
				options.add(full);
			}
		}
		for (String opt : options) {
			if (opt.toLowerCase(Locale.ROOT).startsWith(remaining)) {
				builder.suggest(opt);
			}
		}
		return builder.buildFuture();
	}

	private static @Nullable ResourceKey<Level> resolveDimension(final MinecraftServer server, final String input) {
		String clean = input.trim().toLowerCase(Locale.ROOT);
		return switch (clean) {
			case "overworld", "world", "earth", "minecraft:overworld" -> Level.OVERWORLD;
			case "nether", "the_nether", "minecraft:the_nether" -> Level.NETHER;
			case "end", "the_end", "minecraft:the_end" -> Level.END;
			case "space", "bspace", "ir:space" -> SpaceDimensions.SPACE_LEVEL;
			default -> {
				Identifier parsed = Identifier.tryParse(clean);
				if (parsed == null) {
					yield null;
				}
				ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, parsed);
				yield server.getLevel(key) != null ? key : null;
			}
		};
	}

	private static int executeEnter(final CommandSourceStack source, final String rawDim) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Команда доступна только игроку."));
			return 0;
		}
		ResourceKey<Level> targetKey = resolveDimension(source.getServer(), rawDim);
		if (targetKey == null) {
			source.sendFailure(Component.literal("Измерение «" + rawDim + "» не найдено! Проверь /space list").withStyle(ChatFormatting.RED));
			return 0;
		}
		if (player.level().dimension().equals(targetKey)) {
			source.sendFailure(Component.literal("Вы уже находитесь в этом измерении!").withStyle(ChatFormatting.YELLOW));
			return 0;
		}
		if (SpaceManager.teleportToDimension(player, targetKey)) {
			String label = displayName(targetKey);
			source.sendSuccess(
				() -> Component.literal("Телепортация в: ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(label).withStyle(ChatFormatting.AQUA)),
				false
			);
			return 1;
		}
		source.sendFailure(Component.literal("Не удалось телепортироваться в «" + rawDim + "»."));
		return 0;
	}

	private static int executeBack(final CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			source.sendFailure(Component.literal("Команда доступна только игроку."));
			return 0;
		}
		ResourceKey<Level> target = SpaceManager.resolveBackTarget(player);
		if (target == null || source.getServer().getLevel(target) == null) {
			target = SpaceDimensions.SPACE_LEVEL;
		}
		if (SpaceManager.teleportToDimension(player, target)) {
			String label = displayName(target);
			source.sendSuccess(
				() -> Component.literal("Возврат в: ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(label).withStyle(ChatFormatting.GREEN)),
				false
			);
			return 1;
		}
		source.sendFailure(Component.literal("Не удалось вернуться."));
		return 0;
	}

	private static int executeList(final CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		ResourceKey<Level> current = player != null ? player.level().dimension() : null;
		List<ResourceKey<Level>> keys = new ArrayList<>(source.getServer().levelKeys());
		Collections.sort(keys, (a, b) -> a.identifier().toString().compareToIgnoreCase(b.identifier().toString()));

		source.sendSuccess(() -> Component.literal("=== Доступные измерения (/space list) ===").withStyle(ChatFormatting.GOLD), false);
		for (ResourceKey<Level> key : keys) {
			boolean here = current != null && current.equals(key);
			String idStr = key.identifier().toString();
			String alias = shortAlias(key);
			Component line = Component.literal(here ? " • " : " - ").withStyle(here ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
				.append(Component.literal(alias.isEmpty() ? idStr : alias).withStyle(here ? ChatFormatting.GREEN : ChatFormatting.AQUA))
				.append(Component.literal(alias.isEmpty() ? "" : " (" + idStr + ")").withStyle(ChatFormatting.GRAY))
				.append(here ? Component.literal(" [вы здесь]").withStyle(ChatFormatting.YELLOW) : Component.empty());
			source.sendSuccess(() -> line, false);
		}
		return keys.size();
	}

	private static int sendHelp(final CommandSourceStack source) {
		source.sendSuccess(() -> Component.literal("=== Команды /space ===").withStyle(ChatFormatting.GOLD), false);
		source.sendSuccess(() -> Component.literal("/space enter <измерение>").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — перелёт в overworld / nether / end / space или любое модовое измерение").withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.literal("/space back").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — быстро вернуться в космос (или обратно из космоса)").withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.literal("/space list").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — список всех доступных измерений").withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.literal("/space help").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — показать все команды").withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.literal("/space about").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — информация о порте bSpace").withStyle(ChatFormatting.GRAY)), false);
		source.sendSuccess(() -> Component.literal("/spaces space wipe").withStyle(ChatFormatting.AQUA)
			.append(Component.literal(" — сбросить мир космоса и перегенерировать заново (платформа сохраняется)").withStyle(ChatFormatting.GRAY)), false);
		return 1;
	}

	private static int executeAbout(final CommandSourceStack source) {
		Component msg = Component.literal("Порт плагина bSpace в модовую версию ").withColor(COLOR_LIME)
			.append(Component.literal("by Felgyle").withColor(COLOR_ORANGE));
		source.sendSuccess(() -> msg, false);
		return 1;
	}

	private static String shortAlias(final ResourceKey<Level> key) {
		if (key.equals(Level.OVERWORLD)) {
			return "overworld";
		}
		if (key.equals(Level.NETHER)) {
			return "nether";
		}
		if (key.equals(Level.END)) {
			return "end";
		}
		if (key.equals(SpaceDimensions.SPACE_LEVEL)) {
			return "space";
		}
		return "";
	}

	private static String displayName(final ResourceKey<Level> key) {
		String alias = shortAlias(key);
		return alias.isEmpty() ? key.identifier().toString() : alias + " (" + key.identifier() + ")";
	}
}
