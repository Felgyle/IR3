package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.RuleLog;
import com.felgyle.ir.holddrop.Rules;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;

public final class RuleSync {
	private static final Map<UUID, Integer> TOLD_VERSION = new HashMap<>();
	private static final Map<UUID, Boolean> TOLD_RIGHT = new HashMap<>();
	private static int ticks;

	private RuleSync() {
	}

	static boolean mayChange(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
			|| server != null && server.isSingleplayerOwner(new NameAndId(player.getGameProfile()));
	}

	public static void tick(final MinecraftServer server) {
		if (++ticks % 20 == 0) {
			Rules rules = Throwing.rules();
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				boolean right = mayChange(player);
				if (!Integer.valueOf(rules.version()).equals(TOLD_VERSION.get(player.getUUID()))
					|| !Boolean.valueOf(right).equals(TOLD_RIGHT.get(player.getUUID()))) {
					tell(player, rules, right);
				}
			}
		}
	}

	public static void loggedIn(final ServerPlayer player) {
		RuleLog.know(player.getGameProfile().name(), player.getUUID().toString());
		tell(player, Throwing.rules(), mayChange(player));
	}

	public static void loggedOut(final UUID player) {
		TOLD_VERSION.remove(player);
		TOLD_RIGHT.remove(player);
	}

	private static void tell(final ServerPlayer player, final Rules rules, final boolean right) {
		TOLD_VERSION.put(player.getUUID(), rules.version());
		TOLD_RIGHT.put(player.getUUID(), right);
		if (Loader.get().hasMod(player)) {
			long ago = rules.changedAt <= 0L ? -1L : Math.max(0L, (System.currentTimeMillis() - rules.changedAt) / 1000L);
			Loader.get().toPlayer(player, new Net.RulesNow(rules.values(), right, rules.changedBy, ago));
			List<List<String>> lists = new ArrayList<>();
			for (String key : Rules.LISTS) {
				lists.add(rules.list(key));
			}
			Loader.get().toPlayer(player, new Net.ListsNow(List.copyOf(lists)));
			if (right) {
				Loader.get().toPlayer(player, new Net.Story(0, rules.story.stampsText()));
			}
		}
	}

	private static void tellAll(final MinecraftServer server) {
		if (server == null) {
			return;
		}
		Rules rules = Throwing.rules();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			tell(player, rules, mayChange(player));
		}
	}

	static void askedStory(final ServerPlayer player, final String what) {
		if (mayChange(player) && Loader.get().hasMod(player)) {
			boolean newest = what.isEmpty() || what.startsWith("keep:");
			Loader.get().toPlayer(player, new Net.Story(newest ? 1 : 2, Throwing.rules().story.answer(what, 24000)));
		}
	}

	static void askedMany(final ServerPlayer player, final String how, final String lines) {
		if (mayChange(player)) {
			Throwing.rules().putRaw(RuleLog.lines(lines), player.getGameProfile().name(), how.startsWith("copy: ") ? RuleLog.clean(how) : "Settings");
		}
		tellAll(player.level().getServer());
	}

	static void asked(final ServerPlayer player, final String key, final int value) {
		if (mayChange(player) && Rules.KEYS.contains(key)) {
			Throwing.rules().set(key, value, player.getGameProfile().name());
			tellAll(player.level().getServer());
		} else {
			tell(player, Throwing.rules(), mayChange(player));
		}
	}

	static void askedList(final ServerPlayer player, final String key, final String id, final boolean add) {
		if (mayChange(player) && Rules.LISTS.contains(key)) {
			Throwing.rules().changeList(key, id, add, player.getGameProfile().name());
			tellAll(player.level().getServer());
		} else {
			tell(player, Throwing.rules(), mayChange(player));
		}
	}

	public static void commands(final CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("holddrop")
			.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
			.executes(RuleSync::show);

		for (String key : Rules.KEYS) {
			int at = Rules.KEYS.indexOf(key);
			if (!Rules.isSwitch(key)) {
				root.then(
					Commands.literal(key)
						.executes(RuleSync::show)
						.then(
							Commands.argument("value", IntegerArgumentType.integer(Rules.MIN[at], Rules.MAX[at]))
								.executes(ctx -> set(ctx, key, IntegerArgumentType.getInteger(ctx, "value")))
						)
				);
			} else {
				root.then(
					Commands.literal(key)
						.executes(RuleSync::show)
						.then(
							Commands.argument("on", BoolArgumentType.bool())
								.executes(ctx -> set(ctx, key, BoolArgumentType.getBool(ctx, "on") ? 1 : 0))
						)
				);
			}
		}

		LiteralArgumentBuilder<CommandSourceStack> lists = Commands.literal("list");
		for (String listKey : Rules.LISTS) {
			lists.then(
				Commands.literal(listKey)
					.executes(ctx -> showList(ctx, listKey))
					.then(
						Commands.literal("add")
							.then(
								Commands.argument("id", IdentifierArgument.id())
									.executes(ctx -> setList(ctx, listKey, IdentifierArgument.getId(ctx, "id"), true))
							)
					)
					.then(
						Commands.literal("remove")
							.then(
								Commands.argument("id", IdentifierArgument.id())
									.executes(ctx -> setList(ctx, listKey, IdentifierArgument.getId(ctx, "id"), false))
							)
					)
			);
		}
		root.then(lists);
		dispatcher.register(root);
	}

	private static int show(final CommandContext<CommandSourceStack> ctx) {
		Rules rules = Throwing.rules();
		int[] values = rules.values();
		StringBuilder line = new StringBuilder("Hold Drop to Throw KKP rules for this world:");
		for (int i = 0; i < Rules.KEYS.size(); i++) {
			String key = Rules.KEYS.get(i);
			line.append(' ').append(key).append('=').append(!Rules.isSwitch(key) ? String.valueOf(values[i]) : (values[i] != 0 ? "true" : "false"));
		}
		if (!rules.changedBy.isEmpty()) {
			line.append(" (last changed by ").append(rules.changedBy).append(')');
		}
		ctx.getSource().sendSuccess(() -> Component.literal(line.toString()), false);
		return 1;
	}

	private static int showList(final CommandContext<CommandSourceStack> ctx, final String key) {
		List<String> ids = Throwing.rules().list(key);
		ctx.getSource().sendSuccess(
			() -> Component.literal("Hold Drop to Throw KKP " + key + " (" + ids.size() + "): " + (ids.isEmpty() ? "-" : String.join(", ", ids))),
			false
		);
		return 1;
	}

	private static int setList(final CommandContext<CommandSourceStack> ctx, final String key, final Identifier id, final boolean add) {
		CommandSourceStack source = ctx.getSource();
		if (!Throwing.rules().changeList(key, id.toString(), add, source.getTextName(), "command")) {
			source.sendFailure(Component.literal("Hold Drop to Throw KKP: the list " + key + " is full or the id is not valid"));
			return 0;
		}
		tellAll(source.getServer());
		source.sendSuccess(() -> Component.literal("Hold Drop to Throw KKP: " + id + (add ? " added to " : " taken out of ") + key), true);
		return 1;
	}

	private static int set(final CommandContext<CommandSourceStack> ctx, final String key, final int value) {
		CommandSourceStack source = ctx.getSource();
		Throwing.rules().set(key, value, source.getTextName(), "command");
		tellAll(source.getServer());
		String shown = !Rules.isSwitch(key) ? String.valueOf(Rules.clamp(key, value)) : (value != 0 ? "true" : "false");
		source.sendSuccess(() -> Component.literal("Hold Drop to Throw KKP: " + key + " is now " + shown), true);
		return 1;
	}
}
