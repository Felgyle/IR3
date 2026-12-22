package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Makes vanilla Glass (minecraft:glass) natively equippable as a Space Helmet (no commands!)
 * granting +1 armor protection point (1 ед. защиты) and allowing survival breathing in ir:space.
 */
public final class GlassHelmetSupport {
	private GlassHelmetSupport() {
	}

	public static void initialize() {
		DefaultItemComponentEvents.MODIFY.register(context ->
			context.modify(Items.GLASS, builder -> {
				builder.set(
					DataComponents.EQUIPPABLE,
					Equippable.builder(EquipmentSlot.HEAD)
						.setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
						.setSwappable(true)
						.setDispensable(true)
						.setDamageOnHurt(false)
						.setEquipOnInteract(false)
						.build()
				);
				builder.set(
					DataComponents.ATTRIBUTE_MODIFIERS,
					ItemAttributeModifiers.builder()
						.add(
							Attributes.ARMOR,
							new AttributeModifier(IndustrialReNew.id("glass_helmet_armor"), 1.0D, AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.HEAD
						)
						.build()
				);
			})
		);
	}

	public static boolean isWearingGlassHelmet(final LivingEntity entity) {
		return entity.getItemBySlot(EquipmentSlot.HEAD).is(Items.GLASS);
	}
}
