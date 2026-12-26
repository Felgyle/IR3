package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.IndustrialReNew;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * EquipmentAsset keys, non-electric ArmorMaterials, and Equippable helpers for all IC2 Classic Stage 2 armor & packs.
 */
public final class Ic2ArmorAssets {
	// EquipmentAsset keys (each maps to assets/ir/equipment/<name>.json)
	public static final ResourceKey<EquipmentAsset> RUBBER = asset("ic2_rubber");
	public static final ResourceKey<EquipmentAsset> HAZMAT = asset("ic2_hazmat");
	public static final ResourceKey<EquipmentAsset> COMPOSITE = asset("ic2_composite");
	public static final ResourceKey<EquipmentAsset> BATPACK = asset("ic2_batpack");
	public static final ResourceKey<EquipmentAsset> LAPPACK = asset("ic2_lappack");
	public static final ResourceKey<EquipmentAsset> QUANTUM_PACK = asset("ic2_quantum_pack");
	public static final ResourceKey<EquipmentAsset> JETPACK_FUEL = asset("ic2_jetpack_fuel");
	public static final ResourceKey<EquipmentAsset> JETPACK_ELECTRIC = asset("ic2_jetpack_electric");
	public static final ResourceKey<EquipmentAsset> JETPACK_NUCLEAR = asset("ic2_jetpack_nuclear");
	public static final ResourceKey<EquipmentAsset> JETPACK_COMPACTED = asset("ic2_jetpack_compacted");
	public static final ResourceKey<EquipmentAsset> JETPACK_COMPACTED_ELECTRIC = asset("ic2_jetpack_compacted_electric");
	public static final ResourceKey<EquipmentAsset> JETPACK_COMPACTED_NUCLEAR = asset("ic2_jetpack_compacted_nuclear");
	public static final ResourceKey<EquipmentAsset> SOLAR = asset("ic2_solar");
	public static final ResourceKey<EquipmentAsset> NIGHTVISION = asset("ic2_nightvision");
	public static final ResourceKey<EquipmentAsset> NANO = asset("ic2_nano");
	public static final ResourceKey<EquipmentAsset> QUANTUM = asset("ic2_quantum");

	// Non-electric ArmorMaterials
	public static final ArmorMaterial RUBBER_MATERIAL = new ArmorMaterial(
		12,
		defenseMap(1, 2, 2, 1),
		8,
		SoundEvents.ARMOR_EQUIP_LEATHER,
		0.0F,
		0.0F,
		ItemTags.REPAIRS_LEATHER_ARMOR,
		RUBBER
	);

	public static final ArmorMaterial HAZMAT_MATERIAL = new ArmorMaterial(
		14,
		defenseMap(1, 3, 2, 1),
		6,
		SoundEvents.ARMOR_EQUIP_LEATHER,
		0.0F,
		0.0F,
		ItemTags.REPAIRS_LEATHER_ARMOR,
		HAZMAT
	);

	public static final ArmorMaterial COMPOSITE_MATERIAL = new ArmorMaterial(
		32,
		defenseMap(3, 7, 6, 3),
		10,
		SoundEvents.ARMOR_EQUIP_IRON,
		1.5F,
		0.05F,
		ItemTags.REPAIRS_IRON_ARMOR,
		COMPOSITE
	);

	public static final ArmorMaterial SOLAR_MATERIAL = new ArmorMaterial(
		18,
		defenseMap(2, 5, 4, 2),
		8,
		SoundEvents.ARMOR_EQUIP_IRON,
		0.0F,
		0.0F,
		ItemTags.REPAIRS_IRON_ARMOR,
		SOLAR
	);

	private Ic2ArmorAssets() {
	}

	private static ResourceKey<EquipmentAsset> asset(final String name) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, IndustrialReNew.id(name));
	}

	private static Map<ArmorType, Integer> defenseMap(final int boots, final int chest, final int legs, final int head) {
		Map<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
		map.put(ArmorType.BOOTS, boots);
		map.put(ArmorType.CHESTPLATE, chest);
		map.put(ArmorType.LEGGINGS, legs);
		map.put(ArmorType.HELMET, head);
		map.put(ArmorType.BODY, chest);
		return map;
	}

	/**
	 * Builds unbreakable Equippable properties for EU-powered armor/packs/jetpacks (damage is absorbed via EU instead of durability!).
	 */
	public static Item.Properties electricArmorProperties(
		final EquipmentSlot slot,
		final ResourceKey<EquipmentAsset> assetKey,
		final Holder<SoundEvent> equipSound,
		final int displayArmor,
		final float displayToughness,
		final float knockbackResistance,
		final String idPrefix
	) {
		Equippable equippable = Equippable.builder(slot)
			.setEquipSound(equipSound)
			.setAsset(assetKey)
			.setDamageOnHurt(false)
			.build();

		Item.Properties props = new Item.Properties()
			.stacksTo(1)
			.component(DataComponents.EQUIPPABLE, equippable);

		if (displayArmor > 0 || displayToughness > 0.0F || knockbackResistance > 0.0F) {
			EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(slot);
			ItemAttributeModifiers.Builder mods = ItemAttributeModifiers.builder();
			if (displayArmor > 0) {
				mods.add(
					Attributes.ARMOR,
					new AttributeModifier(IndustrialReNew.id(idPrefix + "_armor"), displayArmor, AttributeModifier.Operation.ADD_VALUE),
					slotGroup
				);
			}
			if (displayToughness > 0.0F) {
				mods.add(
					Attributes.ARMOR_TOUGHNESS,
					new AttributeModifier(IndustrialReNew.id(idPrefix + "_toughness"), displayToughness, AttributeModifier.Operation.ADD_VALUE),
					slotGroup
				);
			}
			if (knockbackResistance > 0.0F) {
				mods.add(
					Attributes.KNOCKBACK_RESISTANCE,
					new AttributeModifier(IndustrialReNew.id(idPrefix + "_kb"), knockbackResistance, AttributeModifier.Operation.ADD_VALUE),
					slotGroup
				);
			}
			props = props.attributes(mods.build());
		}

		return props;
	}
}
