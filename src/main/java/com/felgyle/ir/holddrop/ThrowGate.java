package com.felgyle.ir.holddrop;

import java.util.List;
import java.util.function.Function;

public final class ThrowGate {
	public static final String KIND = "kind:";
	public static final String MOD = "mod:";
	public static final List<Kind> KINDS = List.of(
		new Kind("blade", "weapons", "minecraft:iron_sword"),
		new Kind("axe", "weapons", "minecraft:iron_axe"),
		new Kind("blunt", "weapons", "minecraft:mace"),
		new Kind("spear", "weapons", "minecraft:trident"),
		new Kind("trident", "weapons", "minecraft:trident"),
		new Kind("arrow", "weapons", "minecraft:arrow"),
		new Kind("brick", "weapons", "minecraft:brick"),
		new Kind("tool", "weapons", "minecraft:iron_pickaxe"),
		new Kind("vanilla", "game", "minecraft:snowball"),
		new Kind("splash", "game", "minecraft:splash_potion"),
		new Kind("xp", "game", "minecraft:experience_bottle"),
		new Kind("block", "things", "minecraft:tnt"),
		new Kind("egg", "things", "minecraft:zombie_spawn_egg"),
		new Kind("bucket", "things", "minecraft:water_bucket"),
		new Kind("fire", "things", "minecraft:fire_charge"),
		new Kind("bonemeal", "things", "minecraft:bone_meal"),
		new Kind("drink", "things", "minecraft:potion"),
		new Kind("lead", "things", "minecraft:lead"),
		new Kind("item", "things", "minecraft:bread")
	);
	public static final List<String> GROUPS = List.of("weapons", "game", "things");
	public static final List<String> WEAPONS = List.of("blade", "axe", "blunt", "spear", "trident", "arrow", "brick");

	private ThrowGate() {
	}

	public static String kindKey(final String throwKind, final String shape, final boolean tool, final boolean isLong) {
		return switch (throwKind) {
			case "WEAPON" -> isLong
				? "spear"
				: (tool ? "tool" : ("AXE".equals(shape) ? "axe" : ("BLUNT".equals(shape) ? "blunt" : ("SPEAR".equals(shape) ? "spear" : "blade"))));
			case "TRIDENT" -> "trident";
			case "ARROW" -> "arrow";
			case "BRICK" -> "brick";
			case "BLOCK" -> "block";
			case "EGG" -> "egg";
			case "BUCKET" -> "bucket";
			case "SPLASH" -> "splash";
			case "XP" -> "xp";
			case "VANILLA" -> "vanilla";
			case "FIRE" -> "fire";
			case "BONEMEAL" -> "bonemeal";
			case "DRINK" -> "drink";
			case "LEAD" -> "lead";
			default -> tool ? "tool" : "item";
		};
	}

	public static String namespace(final String id) {
		int at = id == null ? -1 : id.indexOf(':');
		return at < 0 ? "" : id.substring(0, at);
	}

	public static String closedBy(final String id, final String kind, final Function<String, List<String>> lists) {
		if (id != null && !id.isEmpty()) {
			if (lists.apply("noThrow").contains(id)) {
				return "item";
			}
			if (lists.apply("alwaysThrow").contains(id)) {
				return null;
			}
			if (lists.apply("noThrowMods").contains(MOD + namespace(id))) {
				return "mod";
			}
			return lists.apply("noThrowKinds").contains(KIND + kind) ? "kind" : null;
		}
		return null;
	}

	public static int own(final String id, final Function<String, List<String>> lists) {
		return lists.apply("noThrow").contains(id) ? 1 : (lists.apply("alwaysThrow").contains(id) ? 2 : 0);
	}

	public record Kind(String key, String group, String icon) {
	}
}
