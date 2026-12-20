package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * Defines all 30 Sludgy Slimes variants (0..29), their transparency, biome-aware random selection,
 * custom bonus loot drops per category, and TNT-slime helper utilities.
 */
public final class SlimeVariantHelper {
	public static final int VARIANT_COUNT = 30;
	public static final int TNT_FUSE_TICKS = 30;

	public enum Category {
		NORMAL,
		MANGROVE,
		AQUATIC,
		MUDDY,
		HALLOWEEN,
		ORE,
		BOTTLED
	}

	private static final Item[] MANGROVE_DROPS = {
		Items.MUD,
		Items.MANGROVE_PROPAGULE,
		Items.MOSS_BLOCK,
		Items.MANGROVE_ROOTS,
		Items.MOSS_CARPET
	};

	private static final Item[] HALLOWEEN_DROPS = {
		Items.PUMPKIN,
		Items.CARVED_PUMPKIN,
		Items.JACK_O_LANTERN,
		Items.SUGAR,
		Items.STRING,
		Items.COBWEB,
		Items.INK_SAC
	};

	private static final Item[] AQUATIC_DROPS = {
		Items.SMALL_DRIPLEAF,
		Items.BIG_DRIPLEAF,
		Items.SEAGRASS,
		Items.KELP
	};

	private static final Item[] MUDDY_DROPS = {
		Items.HANGING_ROOTS,
		Items.MANGROVE_ROOTS,
		Items.BROWN_MUSHROOM,
		Items.RED_MUSHROOM
	};

	private static final Item[] BOTTLED_DROPS = {
		Items.GLASS_BOTTLE,
		Items.GLASS,
		Items.REDSTONE
	};

	private SlimeVariantHelper() {
	}

	public static Category getCategory(final int variant) {
		if (variant >= 0 && variant <= 4) {
			return Category.NORMAL;
		}
		if (variant >= 5 && variant <= 9) {
			return Category.MANGROVE;
		}
		if (variant >= 10 && variant <= 12) {
			return Category.AQUATIC;
		}
		if (variant >= 13 && variant <= 14) {
			return Category.MUDDY;
		}
		if (variant >= 22 && variant <= 24) {
			return Category.ORE;
		}
		if (variant >= 26 && variant <= 28) {
			return Category.BOTTLED;
		}
		return Category.HALLOWEEN;
	}

	/**
	 * True if this slime variant has a translucent gelatin/glass outer shell where a 3D TNT block
	 * placed inside will be clearly visible! Opaque variants (Pumpkin, Candycorn, Witch, Ore, etc.)
	 * keep their solid shell and display the red "TNT" nameplate.
	 */
	public static boolean isTransparent(final int variant) {
		Category cat = getCategory(variant);
		return switch (cat) {
			case NORMAL, MANGROVE, AQUATIC, MUDDY, BOTTLED -> true;
			case HALLOWEEN -> variant == 18; // Mummy (slime19) has translucent outer layer
			case ORE -> false;
		};
	}

	/**
	 * Picks a Sludgy Slime variant with gentle biome preference while keeping all 7 categories discoverable.
	 */
	public static int pickSpawnVariant(final ServerLevel level, final Slime slime) {
		RandomSource rng = slime.getRandom();
		Holder<Biome> biome = level.getBiome(slime.blockPosition());
		if (biome.is(Biomes.MANGROVE_SWAMP) && rng.nextFloat() < 0.65F) {
			return 5 + rng.nextInt(5); // Mangrove 5..9
		}
		if (biome.is(Biomes.SWAMP) && rng.nextFloat() < 0.55F) {
			return 10 + rng.nextInt(5); // Aquatic 10..12 or Muddy 13..14
		}
		// Balanced roll across all 7 categories so players encounter every variety naturally!
		int roll = rng.nextInt(100);
		if (roll < 28) {
			return rng.nextInt(5); // Normal (0..4)
		} else if (roll < 44) {
			return 5 + rng.nextInt(5); // Mangrove (5..9)
		} else if (roll < 56) {
			return 10 + rng.nextInt(3); // Aquatic (10..12)
		} else if (roll < 66) {
			return 13 + rng.nextInt(2); // Muddy (13..14)
		} else if (roll < 79) {
			int[] halloween = {15, 16, 17, 18, 19, 20, 21, 25, 29};
			return halloween[rng.nextInt(halloween.length)];
		} else if (roll < 89) {
			return 22 + rng.nextInt(3); // Ore (22..24)
		} else {
			return 26 + rng.nextInt(3); // Bottled (26..28)
		}
	}

	/**
	 * Drops category-specific bonus loot on slime death (in addition to vanilla slimeballs).
	 */
	public static void dropBonusLoot(final ServerLevel level, final Slime slime) {
		int variant = ModAttachments.getSlimeVariant(slime);
		if (variant < 0 || variant >= VARIANT_COUNT) {
			return;
		}
		Category cat = getCategory(variant);
		if (cat == Category.NORMAL) {
			return;
		}

		RandomSource rng = slime.getRandom();
		// Larger slimes have a higher bonus drop chance; tiny slimes also have a nice chance (45%)
		float chance = slime.getSize() <= 1 ? 0.45F : (slime.getSize() == 2 ? 0.65F : 0.85F);
		if (rng.nextFloat() > chance) {
			return;
		}

		Item dropItem = switch (cat) {
			case MANGROVE -> MANGROVE_DROPS[rng.nextInt(MANGROVE_DROPS.length)];
			case HALLOWEEN -> HALLOWEEN_DROPS[rng.nextInt(HALLOWEEN_DROPS.length)];
			case AQUATIC -> AQUATIC_DROPS[rng.nextInt(AQUATIC_DROPS.length)];
			case MUDDY -> MUDDY_DROPS[rng.nextInt(MUDDY_DROPS.length)];
			case BOTTLED -> BOTTLED_DROPS[rng.nextInt(BOTTLED_DROPS.length)];
			case ORE -> {
				int r = rng.nextInt(100);
				if (r < 22) {
					yield Items.DIAMOND;
				} else if (r < 55) {
					yield Items.EMERALD;
				} else {
					yield Items.GLOW_INK_SAC;
				}
			}
			case NORMAL -> null;
		};

		if (dropItem != null) {
			ItemEntity entity = new ItemEntity(level, slime.getX(), slime.getY() + 0.25D, slime.getZ(), new ItemStack(dropItem));
			level.addFreshEntity(entity);
		}
	}

	/**
	 * Embeds TNT inside a slime: marks it as TNT-loaded and gives it a red "TNT" nameplate.
	 */
	public static void embedTnt(final Slime slime) {
		ModAttachments.setSlimeHasTnt(slime, true);
		slime.setCustomName(Component.literal("TNT").withStyle(ChatFormatting.RED));
		slime.setCustomNameVisible(true);
		slime.playSound(SoundEvents.SLIME_SQUISH, 1.0F, 0.85F);
	}

	/**
	 * Ignites a TNT-loaded slime with Flint & Steel so it hisses, swells, and explodes after TNT_FUSE_TICKS!
	 */
	public static void igniteTnt(final Slime slime) {
		ModAttachments.setSlimeTntFuse(slime, TNT_FUSE_TICKS);
		slime.playSound(SoundEvents.TNT_PRIMED, 1.0F, 1.0F);
	}
}
