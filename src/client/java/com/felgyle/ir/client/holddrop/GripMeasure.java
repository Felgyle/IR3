package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.WeaponWords;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class GripMeasure {
	private static final Map<String, double[]> SEEN = new HashMap<>();
	private static double sword;
	private static List<String> PACKS = List.of();
	private static boolean IN_WORLD;
	private static List<TagKey<Item>> thrustTags;
	private static List<TagKey<Item>> greatTags;

	private GripMeasure() {
	}

	public static Function<String, double[]> measurer() {
		return GripMeasure::of;
	}

	public static synchronized double[] of(final String id) {
		List<String> packs = List.copyOf(Minecraft.getInstance().options.resourcePacks);
		boolean inWorld = Minecraft.getInstance().level != null;
		if (!packs.equals(PACKS) || inWorld != IN_WORLD) {
			IN_WORLD = inWorld;
			SEEN.clear();
			sword = 0.0;
			PACKS = packs;
		}

		double[] seen = SEEN.get(id);
		if (seen != null) {
			return seen;
		}
		Identifier key = Identifier.tryParse(id);
		Item item = key == null ? null : BuiltInRegistries.ITEM.getValue(key);
		if (item == null || item == Items.AIR) {
			return null;
		}
		ItemStack stack;
		try {
			stack = new ItemStack(item);
		} catch (RuntimeException ignored) {
			return null;
		}

		Minecraft mc = Minecraft.getInstance();
		boolean loaded = mc.gui.overlay() == null;
		double length = 0.0;
		if (loaded) {
			try {
				if (sword <= 0.0) {
					sword = diameter(points(mc, new ItemStack(Items.IRON_SWORD)));
				}
				double drawn = diameter(points(mc, stack));
				length = sword > 0.0 && drawn > 0.0 ? drawn / sword : 0.0;
			} catch (RuntimeException ignored) {
				length = 0.0;
			}
		}

		double speed = attribute(stack, Attributes.ATTACK_SPEED);
		double damage = attribute(stack, Attributes.ATTACK_DAMAGE);
		double[] out = new double[]{
			tag(stack),
			length,
			speed == 0.0 ? 0.0 : 4.0 + speed,
			damage == 0.0 ? 0.0 : 1.0 + damage,
			reach(stack)
		};
		if (loaded) {
			SEEN.put(id, out);
		}
		return out;
	}

	private static double tag(final ItemStack stack) {
		if (thrustTags == null) {
			thrustTags = tags(WeaponWords.TAGS_THRUST);
			greatTags = tags(WeaponWords.TAGS_GREAT);
		}
		for (TagKey<Item> t : greatTags) {
			if (stack.is(t)) {
				return WeaponWords.Build.GREAT.ordinal();
			}
		}
		for (TagKey<Item> tx : thrustTags) {
			if (stack.is(tx)) {
				return WeaponWords.Build.THRUST.ordinal();
			}
		}
		return -1.0;
	}

	private static double reach(final ItemStack stack) {
		double[] sum = new double[]{0.0};
		boolean[] any = new boolean[]{false};
		modifiers(stack).forEach(EquipmentSlot.MAINHAND, (attribute, mod) -> {
			if (attribute.is(Attributes.ENTITY_INTERACTION_RANGE) && mod.operation() == Operation.ADD_VALUE) {
				sum[0] += mod.amount();
				any[0] = true;
			}
		});
		return any[0] ? 3.0 + sum[0] : 0.0;
	}

	private static List<float[]> points(final Minecraft mc, final ItemStack stack) {
		List<float[]> out = new ArrayList<>();
		ItemStackRenderState state = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.level, null, 0);
		state.visitExtents(v -> out.add(new float[]{v.x(), v.y(), v.z()}));
		return out;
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

	private static double diameter(final List<float[]> points) {
		if (points.size() < 2) {
			return 0.0;
		}
		float[] a = farthest(points, points.get(0));
		float[] b = farthest(points, a);
		double dx = a[0] - b[0];
		double dy = a[1] - b[1];
		double dz = a[2] - b[2];
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static float[] farthest(final List<float[]> points, final float[] from) {
		float[] best = from;
		double far = -1.0;
		for (float[] p : points) {
			double dx = p[0] - from[0];
			double dy = p[1] - from[1];
			double dz = p[2] - from[2];
			double d = dx * dx + dy * dy + dz * dz;
			if (d > far) {
				far = d;
				best = p;
			}
		}
		return best;
	}
}
