package com.okoro4ok.ir.world.entity;

import com.okoro4ok.ir.registry.ModAttachments;
import com.okoro4ok.ir.registry.ModItems;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * Defines all 30 Sludgy Slimes variants (0..29), their transparency, biome-aware random selection,
 * per-variant independent bonus loot drops, and TNT-slime helper utilities.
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

	private static final Item[] RANDOM_CANDY_POOL = {
		Items.COOKIE,
		Items.PUMPKIN_PIE,
		Items.SWEET_BERRIES,
		Items.SUGAR,
		Items.GLOW_BERRIES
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
	 * Drops per-variant bonus loot on slime death.
	 * <p>
	 * Rules:
	 * <ul>
	 *   <li>Slimeball has the highest drop rate (vanilla drop on small slimes + high independent slimeball chance).</li>
	 *   <li>All other thematic items for that specific slime variant roll independently at an EQUAL chance,
	 *       so multiple items can drop together independently of slimeballs.</li>
	 *   <li>Whole {@link Items#DIAMOND} in the diamond miner slime (variant 22) is the rarest drop (~5x rarer).</li>
	 * </ul>
	 */
	public static void dropBonusLoot(final ServerLevel level, final Slime slime) {
		int variant = ModAttachments.getSlimeVariant(slime);
		if (variant < 0 || variant >= VARIANT_COUNT) {
			return;
		}

		RandomSource rng = slime.getRandom();
		// Slimeball always has the highest chance (vanilla already drops 0-2 on tiny slimes;
		// medium/large slimes also get a high independent slimeball drop chance on death)
		float slimeChance = slime.getSize() <= 1 ? 0.55F : (slime.getSize() == 2 ? 0.75F : 0.90F);
		if (slime.getSize() > 1 && rng.nextFloat() < slimeChance) {
			spawnDrop(level, slime, new ItemStack(Items.SLIME_BALL));
		}

		// Equal independent drop chance for every regular bonus item of this slime variant
		float equalChance = slime.getSize() <= 1 ? 0.22F : (slime.getSize() == 2 ? 0.30F : 0.38F);
		// Rarest drop in the entire table: whole Diamond from the diamond miner slime (variant 22)
		float rarestDiamondChance = slime.getSize() <= 1 ? 0.04F : (slime.getSize() == 2 ? 0.06F : 0.08F);

		switch (variant) {
			// Normal (0..4) & Plain Aquatic (10): slime only
			case 0, 1, 2, 3, 4, 10 -> {
			}

			// Mangrove (5..9)
			case 5 -> tryDropItems(level, slime, rng, equalChance, Items.MUD);
			case 6 -> tryDropItems(level, slime, rng, equalChance, Items.MANGROVE_PROPAGULE, Items.MUD);
			case 7 -> tryDropItems(level, slime, rng, equalChance, Items.MOSS_BLOCK, Items.MOSS_CARPET);
			case 8 -> tryDropItems(level, slime, rng, equalChance, Items.HANGING_ROOTS, Items.MANGROVE_ROOTS);
			case 9 -> tryDropItems(level, slime, rng, equalChance, Items.MOSS_BLOCK, Items.HANGING_ROOTS, Items.MANGROVE_ROOTS);

			// Aquatic & Muddy Swamp (11..14)
			case 11 -> tryDropItems(level, slime, rng, equalChance, Items.SMALL_DRIPLEAF, Items.BIG_DRIPLEAF, Items.LILY_PAD);
			case 12 -> tryDropItems(level, slime, rng, equalChance, Items.SHORT_GRASS, Items.SEAGRASS, Items.KELP);
			case 13 -> tryDropItems(level, slime, rng, equalChance, Items.HANGING_ROOTS, Items.MANGROVE_ROOTS, Items.DEAD_BUSH);
			case 14 -> tryDropItems(level, slime, rng, equalChance, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM_BLOCK);

			// Halloween (15..21, 25, 29)
			case 15, 16 -> {
				tryDropItems(level, slime, rng, equalChance, Items.PUMPKIN, Items.CARVED_PUMPKIN, Items.JACK_O_LANTERN);
				tryDropRandomCandy(level, slime, rng, equalChance);
			}
			case 17 -> {
				tryDropItems(level, slime, rng, equalChance, Items.SUGAR, Items.HONEY_BOTTLE);
				tryDropRandomCandy(level, slime, rng, equalChance);
			}
			case 18 -> tryDropItems(level, slime, rng, equalChance, Items.STRING, Items.COBWEB, Items.WOOL.lightGray());
			case 19 -> tryDropItems(level, slime, rng, equalChance, Items.STICK, Items.GOLD_NUGGET, Items.WOOL.black());
			case 20 -> tryDropItems(level, slime, rng, equalChance, Items.BONE, Items.BONE_MEAL, Items.WOOL.gray(), Items.STICK, Items.GOLD_NUGGET);
			case 21 -> {
				tryDropItems(level, slime, rng, equalChance, Items.STRING, Items.COBWEB, Items.PHANTOM_MEMBRANE);
				tryDropRandomCandy(level, slime, rng, equalChance);
			}
			case 25 -> tryDropItems(level, slime, rng, equalChance, Items.SPIDER_EYE, Items.ROTTEN_FLESH);
			case 29 -> {
				tryDropItems(level, slime, rng, equalChance, Items.INK_SAC, Items.SPIDER_EYE);
				tryDropRandomCandy(level, slime, rng, equalChance);
			}

			// Ore / Miner Slimes (22..24)
			case 22 -> {
				tryDropItems(level, slime, rng, equalChance, ModItems.DIAMOND_NUGGET, Items.TUFF, Items.DEEPSLATE, Items.STONE);
				// Whole diamond is the rarest drop
				if (rng.nextFloat() < rarestDiamondChance) {
					spawnDrop(level, slime, new ItemStack(Items.DIAMOND));
				}
			}
			case 23 -> tryDropItems(level, slime, rng, equalChance, Items.EMERALD, Items.STONE, Items.TUFF, Items.DEEPSLATE);
			case 24 -> tryDropItems(level, slime, rng, equalChance, Items.GLOW_INK_SAC, Items.STONE, Items.TUFF, Items.DEEPSLATE);

			// Bottled Slimes (26..28)
			case 26 -> {
				tryDropItems(level, slime, rng, equalChance, Items.GLASS_BOTTLE, Items.GLASS, Items.SPIDER_EYE);
				if (rng.nextFloat() < equalChance) {
					spawnDrop(level, slime, PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION));
				}
			}
			case 27 -> {
				tryDropItems(level, slime, rng, equalChance, Items.GLASS_BOTTLE, Items.GLASS);
				if (rng.nextFloat() < equalChance) {
					spawnDrop(level, slime, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.OOZING));
				}
				if (rng.nextFloat() < equalChance) {
					spawnDrop(level, slime, PotionContents.createItemStack(Items.POTION, Potions.OOZING));
				}
			}
			case 28 -> {
				tryDropItems(level, slime, rng, equalChance, Items.GLASS_BOTTLE, Items.GLASS);
				if (rng.nextFloat() < equalChance) {
					spawnDrop(level, slime, PotionContents.createItemStack(Items.POTION, Potions.REGENERATION));
				}
			}
			default -> {
			}
		}
	}

	private static void tryDropItems(
		final ServerLevel level,
		final Slime slime,
		final RandomSource rng,
		final float chance,
		final Item... items
	) {
		for (Item item : items) {
			if (rng.nextFloat() < chance) {
				spawnDrop(level, slime, new ItemStack(item));
			}
		}
	}

	private static void tryDropRandomCandy(
		final ServerLevel level,
		final Slime slime,
		final RandomSource rng,
		final float chance
	) {
		if (rng.nextFloat() < chance) {
			Item candy = RANDOM_CANDY_POOL[rng.nextInt(RANDOM_CANDY_POOL.length)];
			spawnDrop(level, slime, new ItemStack(candy));
		}
	}

	private static void spawnDrop(final ServerLevel level, final Slime slime, final ItemStack stack) {
		ItemEntity entity = new ItemEntity(level, slime.getX(), slime.getY() + 0.25D, slime.getZ(), stack);
		level.addFreshEntity(entity);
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
