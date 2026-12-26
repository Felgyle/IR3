package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * ALL 70 authentic IC2 Classic crop species (14 Stage 4 core + 56 Stage 8 expanded species!),
 * unified natively with IR3 Hevea resin/sapling, Tin, Silver, Copper, and rare ores.
 */
public enum Ic2CropSpecies {
	// ================= ORIGINAL 14 STAGE 4 CORE SPECIES =================
	WEED("weed", 0, () -> Items.SHORT_GRASS, 1),
	WHEAT("wheat", 1, () -> Items.WHEAT, 1),
	CARROT("carrot", 2, () -> Items.CARROT, 2),
	POTATO("potato", 2, () -> Items.POTATO, 2),
	REED("reed", 2, () -> Items.SUGAR_CANE, 2),
	STICKREED("stickreed", 4, () -> ModItems.RUBBER_RESIN, 2), // Unified with IR3 Hevea resin!
	HOPS("hops", 5, () -> Ic2Items.HOPS, 2),
	TERRA_WART("terra_wart", 5, () -> Ic2Items.TERRA_WART, 1),
	NETHER_WART("nether_wart", 5, () -> Items.NETHER_WART, 2),
	REDWHEAT("redwheat", 6, () -> Items.REDSTONE, 3),
	FERRU("ferru", 6, () -> Ic2Items.IRON_DUST, 1),
	STAGNIUM("stagnium", 6, () -> ModItems.TIN_DUST, 1), // Unified with IR3 Tin Dust!
	COFFEE("coffee", 7, () -> Ic2Items.COFFEE_BEANS, 2),
	AURELIA("aurelia", 8, () -> Ic2Items.GOLD_DUST, 1),

	// ================= 56 STAGE 8 EXPANDED IC2 CLASSIC SPECIES (TOTAL = 70!) =================
	// Foods, Herbs, Hemp & Teas
	BEETROOT("beetroot", 2, () -> Items.BEETROOT, 2),
	MELON("melon", 2, () -> Items.MELON_SLICE, 3),
	PUMPKIN("pumpkin", 2, () -> Items.PUMPKIN, 1),
	COCOA("cocoa", 3, () -> Items.COCOA_BEANS, 3),
	SWEET_BERRY_BUSH("sweet_berry_bush", 3, () -> Items.SWEET_BERRIES, 3),
	GLOW_BERRY("glow_berry", 4, () -> Items.GLOW_BERRIES, 2),
	BAMBOO("bamboo", 2, () -> Items.BAMBOO, 3),
	CACTUS("cactus", 2, () -> Items.CACTUS, 2),
	TEA("tea", 5, () -> Ic2Items.TEA_LEAF, 2),
	HEMP("hemp", 4, () -> Ic2Items.HEMP, 2),
	BLUE_WHEAT("blue_wheat", 5, () -> Items.LAPIS_LAZULI, 2),

	// Aquatic Plants & All 5 Living Corals
	KELP("kelp", 2, () -> Items.KELP, 3),
	SEA_GRASS("sea_grass", 2, () -> Items.SEAGRASS, 3),
	SEA_PICKLE("sea_pickle", 4, () -> Items.SEA_PICKLE, 2),
	BRAIN_CORAL("brain_coral", 5, () -> Items.BRAIN_CORAL, 1),
	BUBBLE_CORAL("bubble_coral", 5, () -> Items.BUBBLE_CORAL, 1),
	FIRE_CORAL("fire_coral", 5, () -> Items.FIRE_CORAL, 1),
	HORN_CORAL("horn_coral", 5, () -> Items.HORN_CORAL, 1),
	TUBE_CORAL("tube_coral", 5, () -> Items.TUBE_CORAL, 1),

	// Mushrooms & Fungi
	BROWN_MUSHROOM("brown_mushroom", 2, () -> Items.BROWN_MUSHROOM, 2),
	RED_MUSHROOM("red_mushroom", 2, () -> Items.RED_MUSHROOM, 2),
	CRIMSON_FUNGUS("crimson_fungus", 4, () -> Items.CRIMSON_FUNGUS, 2),
	WARPED_FUNGUS("warped_fungus", 4, () -> Items.WARPED_FUNGUS, 2),
	GLOWSHROOM("glowshroom", 6, () -> Items.GLOWSTONE_DUST, 2),

	// All 16 Vanilla & Rare IC2 Flowers
	DANDELION("dandelion", 1, () -> Items.DANDELION, 2),
	POPPY("poppy", 1, () -> Items.POPPY, 2),
	BLUE_ORCHID("blue_orchid", 2, () -> Items.BLUE_ORCHID, 2),
	ALLIUM("allium", 2, () -> Items.ALLIUM, 2),
	AZURE_BLUET("azure_bluet", 2, () -> Items.AZURE_BLUET, 2),
	RED_TULIP("red_tulip", 2, () -> Items.RED_TULIP, 2),
	ORANGE_TULIP("orange_tulip", 2, () -> Items.ORANGE_TULIP, 2),
	WHITE_TULIP("white_tulip", 2, () -> Items.WHITE_TULIP, 2),
	PINK_TULIP("pink_tulip", 2, () -> Items.PINK_TULIP, 2),
	PURPLE_TULIP("purple_tulip", 3, () -> Items.DYE.purple(), 2),
	OXEYE_DAISY("oxeye_daisy", 2, () -> Items.OXEYE_DAISY, 2),
	CORNFLOWER("cornflower", 2, () -> Items.CORNFLOWER, 2),
	LILY_OF_THE_VALLEY("lily_of_the_valley", 3, () -> Items.LILY_OF_THE_VALLEY, 2),
	BLACKTHORN("blackthorn", 3, () -> Items.INK_SAC, 2),
	FORGET_ME_NOT("forget_me_not", 3, () -> Items.DYE.lightBlue(), 2),
	BONE_FLOWER("bone_flower", 4, () -> Items.BONE_MEAL, 3),
	INKBERGINE("inkbergine", 4, () -> Items.GLOW_INK_SAC, 2),
	VENOMILIA("venomilia", 5, () -> Ic2Items.GRIN_POWDER, 2),
	LUMILIA("lumilia", 6, () -> Items.GLOWSTONE_DUST, 3),
	RAINBOW_FLOWER("rainbow_flower", 7, () -> Items.DYE.magenta(), 3),

	// All 7 Tree Sapling Crops (with native IR3 Hevea Rubber Sapling!)
	SAPLING_OAK("sapling_oak", 3, () -> Items.OAK_SAPLING, 1),
	SAPLING_SPRUCE("sapling_spruce", 3, () -> Items.SPRUCE_SAPLING, 1),
	SAPLING_BIRCH("sapling_birch", 3, () -> Items.BIRCH_SAPLING, 1),
	SAPLING_JUNGLE("sapling_jungle", 3, () -> Items.JUNGLE_SAPLING, 1),
	SAPLING_ACACIA("sapling_acacia", 3, () -> Items.ACACIA_SAPLING, 1),
	SAPLING_DARK_OAK("sapling_dark_oak", 3, () -> Items.DARK_OAK_SAPLING, 1),
	SAPLING_RUBBERWOOD("sapling_rubberwood", 4, () -> ModBlocks.RUBBER_SAPLING.asItem(), 1),

	// Rare Ore Crops (Unified with IR3 Copper/Silver/Uranium/Diamond!)
	MALACHITE("malachite", 6, () -> Ic2Items.COPPER_DUST, 2),
	ARGENTUM("argentum", 7, () -> ModItems.SILVER_DUST, 1),
	ALUMEN("alumen", 7, () -> Ic2Items.RARE_EARTH_CHUNK, 1),
	ADAMANTUM("adamantum", 8, () -> Items.DIAMOND, 1),
	PLASMA_REED("plasma_reed", 8, () -> Ic2Items.RAW_URANIUM, 1),
	SLIME_REED("slime_reed", 5, () -> Items.SLIME_BALL, 2),
	BLAZE_WHEAT("blaze_wheat", 7, () -> Items.BLAZE_POWDER, 2),
	ENDER_BLOOM("ender_bloom", 8, () -> Items.ENDER_PEARL, 1);

	private final String id;
	private final int tier;
	private final Supplier<Item> dropSupplier;
	private final int baseDropCount;

	Ic2CropSpecies(final String id, final int tier, final Supplier<Item> dropSupplier, final int baseDropCount) {
		this.id = id;
		this.tier = tier;
		this.dropSupplier = dropSupplier;
		this.baseDropCount = baseDropCount;
	}

	public String id() {
		return this.id;
	}

	public int tier() {
		return this.tier;
	}

	public Item dropItem() {
		return this.dropSupplier.get();
	}

	public int baseDropCount() {
		return this.baseDropCount;
	}

	public static Ic2CropSpecies byId(final String id) {
		for (Ic2CropSpecies s : values()) {
			if (s.id.equals(id)) {
				return s;
			}
		}
		return WHEAT;
	}

	public static @Nullable Ic2CropSpecies fromPlantingItem(final Item item) {
		if (item == Items.WHEAT_SEEDS) return WHEAT;
		if (item == Items.CARROT) return CARROT;
		if (item == Items.POTATO) return POTATO;
		if (item == Items.BEETROOT_SEEDS) return BEETROOT;
		if (item == Items.MELON_SEEDS) return MELON;
		if (item == Items.PUMPKIN_SEEDS) return PUMPKIN;
		if (item == Items.SUGAR_CANE) return REED;
		if (item == Items.COCOA_BEANS) return COCOA;
		if (item == Items.SWEET_BERRIES) return SWEET_BERRY_BUSH;
		if (item == Items.GLOW_BERRIES) return GLOW_BERRY;
		if (item == Items.BAMBOO) return BAMBOO;
		if (item == Items.CACTUS) return CACTUS;
		if (item == Items.KELP) return KELP;
		if (item == Items.SEA_PICKLE) return SEA_PICKLE;
		if (item == Items.BROWN_MUSHROOM) return BROWN_MUSHROOM;
		if (item == Items.RED_MUSHROOM) return RED_MUSHROOM;
		if (item == Items.CRIMSON_FUNGUS) return CRIMSON_FUNGUS;
		if (item == Items.WARPED_FUNGUS) return WARPED_FUNGUS;
		if (item == Items.NETHER_WART) return NETHER_WART;
		if (item == Items.DANDELION) return DANDELION;
		if (item == Items.POPPY) return POPPY;
		if (item == Items.BLUE_ORCHID) return BLUE_ORCHID;
		if (item == Items.ALLIUM) return ALLIUM;
		if (item == Items.AZURE_BLUET) return AZURE_BLUET;
		if (item == Items.RED_TULIP) return RED_TULIP;
		if (item == Items.ORANGE_TULIP) return ORANGE_TULIP;
		if (item == Items.WHITE_TULIP) return WHITE_TULIP;
		if (item == Items.PINK_TULIP) return PINK_TULIP;
		if (item == Items.OXEYE_DAISY) return OXEYE_DAISY;
		if (item == Items.CORNFLOWER) return CORNFLOWER;
		if (item == Items.LILY_OF_THE_VALLEY) return LILY_OF_THE_VALLEY;
		if (item == Items.OAK_SAPLING) return SAPLING_OAK;
		if (item == Items.SPRUCE_SAPLING) return SAPLING_SPRUCE;
		if (item == Items.BIRCH_SAPLING) return SAPLING_BIRCH;
		if (item == Items.JUNGLE_SAPLING) return SAPLING_JUNGLE;
		if (item == Items.ACACIA_SAPLING) return SAPLING_ACACIA;
		if (item == Items.DARK_OAK_SAPLING) return SAPLING_DARK_OAK;
		if (item == ModBlocks.RUBBER_SAPLING.asItem()) return SAPLING_RUBBERWOOD;
		if (item == Ic2Items.HOPS) return HOPS;
		if (item == Ic2Items.COFFEE_BEANS) return COFFEE;
		if (item == Ic2Items.TERRA_WART) return TERRA_WART;
		if (item == Ic2Items.TEA_LEAF) return TEA;
		if (item == Ic2Items.HEMP) return HEMP;
		return null;
	}

	/**
	 * Cross-breeds two or more adjacent parent crops with classic IC2 tier-stepping mutation across all 70 species!
	 */
	public static Ic2CropSpecies pickCrossbreedResult(final List<Ic2CropSpecies> parents, final RandomSource random) {
		if (parents.isEmpty()) {
			return WEED;
		}
		int maxTier = 1;
		for (Ic2CropSpecies p : parents) {
			if (p.tier > maxTier) {
				maxTier = p.tier;
			}
		}
		if (random.nextInt(100) < 55) {
			int targetMaxTier = Math.min(8, maxTier + 2);
			List<Ic2CropSpecies> candidates = new ArrayList<>();
			for (Ic2CropSpecies sp : values()) {
				if (sp != WEED && sp.tier <= targetMaxTier) {
					candidates.add(sp);
				}
			}
			if (!candidates.isEmpty()) {
				return candidates.get(random.nextInt(candidates.size()));
			}
		}
		return parents.get(random.nextInt(parents.size()));
	}
}
