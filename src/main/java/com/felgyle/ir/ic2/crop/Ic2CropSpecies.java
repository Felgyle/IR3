package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * 14 authentic IC2 Classic crop species with tiers, harvest drops (unified with IR3 Hevea resin & Tin!),
 * and cross-breeding mutation table.
 */
public enum Ic2CropSpecies {
	WEED("weed", 0, () -> Items.SHORT_GRASS, 1),
	WHEAT("wheat", 1, () -> Items.WHEAT, 1),
	CARROT("carrot", 2, () -> Items.CARROT, 2),
	POTATO("potato", 2, () -> Items.POTATO, 2),
	REED("reed", 2, () -> Items.SUGAR_CANE, 2),
	STICKREED("stickreed", 4, () -> ModItems.RUBBER_RESIN, 2), // Unified directly with IR3 Hevea resin!
	HOPS("hops", 5, () -> Ic2Items.HOPS, 2),
	TERRA_WART("terra_wart", 5, () -> Ic2Items.TERRA_WART, 1),
	NETHER_WART("nether_wart", 5, () -> Items.NETHER_WART, 2),
	REDWHEAT("redwheat", 6, () -> Items.REDSTONE, 3),
	FERRU("ferru", 6, () -> Ic2Items.IRON_DUST, 1),
	STAGNIUM("stagnium", 6, () -> ModItems.TIN_DUST, 1), // Unified directly with IR3 Tin Dust!
	COFFEE("coffee", 7, () -> Ic2Items.COFFEE_BEANS, 2),
	AURELIA("aurelia", 8, () -> Ic2Items.GOLD_DUST, 1);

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
		if (item == Items.WHEAT_SEEDS) {
			return WHEAT;
		}
		if (item == Items.CARROT) {
			return CARROT;
		}
		if (item == Items.POTATO) {
			return POTATO;
		}
		if (item == Items.SUGAR_CANE) {
			return REED;
		}
		if (item == Items.NETHER_WART) {
			return NETHER_WART;
		}
		if (item == Ic2Items.HOPS) {
			return HOPS;
		}
		if (item == Ic2Items.COFFEE_BEANS) {
			return COFFEE;
		}
		if (item == Ic2Items.TERRA_WART) {
			return TERRA_WART;
		}
		return null;
	}

	/**
	 * Cross-breeds two or more adjacent parent crops with classic IC2 tier-stepping mutation!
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
		// 55% chance to mutate to a new species within [1 .. maxTier + 2], otherwise inherit a parent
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
