package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.WeaponWords;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class HeavyFacts {
	private static List<TagKey<Item>> thrustTags;
	private static List<TagKey<Item>> greatTags;
	private static List<TagKey<Item>> heavyTags;

	private HeavyFacts() {
	}

	public static double[] of(final ItemStack stack) {
		if (heavyTags == null) {
			thrustTags = tags(WeaponWords.TAGS_THRUST);
			greatTags = tags(WeaponWords.TAGS_GREAT);
			heavyTags = tags(WeaponWords.TAGS_HEAVY);
		}
		double grip = in(stack, greatTags)
			? WeaponWords.Build.GREAT.ordinal()
			: (in(stack, thrustTags) ? WeaponWords.Build.THRUST.ordinal() : -1.0);
		double speed = attribute(stack, Attributes.ATTACK_SPEED);
		double damage = attribute(stack, Attributes.ATTACK_DAMAGE);
		return new double[]{
			grip,
			in(stack, heavyTags) ? 1.0 : 0.0,
			speed == 0.0 ? 0.0 : 4.0 + speed,
			damage == 0.0 ? 0.0 : 1.0 + damage
		};
	}

	public static double[] of(final String id) {
		Identifier key = Identifier.tryParse(id);
		Item item = key == null ? null : BuiltInRegistries.ITEM.getValue(key);
		if (item != null && item != Items.AIR) {
			try {
				return of(new ItemStack(item));
			} catch (RuntimeException ignored) {
				return null;
			}
		}
		return null;
	}

	private static boolean in(final ItemStack stack, final List<TagKey<Item>> tags) {
		for (TagKey<Item> t : tags) {
			if (stack.is(t)) {
				return true;
			}
		}
		return false;
	}

	private static ItemAttributeModifiers modifiers(final ItemStack stack) {
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
	}

	private static double attribute(final ItemStack stack, final Holder<Attribute> which) {
		double[] sum = new double[]{0.0};
		modifiers(stack).forEach(EquipmentSlot.MAINHAND, (attribute, mod) -> {
			if (attribute.is(which) && mod.operation() == Operation.ADD_VALUE) {
				sum[0] += mod.amount();
			}
		});
		return sum[0];
	}

	private static List<TagKey<Item>> tags(final List<String> ids) {
		List<TagKey<Item>> out = new ArrayList<>();
		for (String id : ids) {
			Identifier key = Identifier.tryParse(id);
			if (key != null) {
				out.add(TagKey.create(Registries.ITEM, key));
			}
		}
		return out;
	}
}
