package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Item tags controlling which wearable accessories fit into each cosmetic slot.
 */
public final class ModItemTags {
	public static final TagKey<Item> GLASSES = TagKey.create(Registries.ITEM, IndustrialReNew.id("glasses"));
	public static final TagKey<Item> MASKS = TagKey.create(Registries.ITEM, IndustrialReNew.id("masks"));
	public static final TagKey<Item> HATS = TagKey.create(Registries.ITEM, IndustrialReNew.id("hats"));
	public static final TagKey<Item> EARS = TagKey.create(Registries.ITEM, IndustrialReNew.id("ears"));

	private ModItemTags() {
	}
}
