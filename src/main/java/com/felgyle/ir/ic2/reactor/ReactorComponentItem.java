package com.felgyle.ir.ic2.reactor;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Unified item class for all 16 authentic IC2 Classic Nuclear Reactor internal components:
 * Uranium Fuel Cells (Single/Dual/Quad), Coolant Cells (10k/30k/60k), Heat Vents (Basic/Reactor/Overclocked/Component),
 * Heat Exchangers (Basic/Advanced), Reactor Plating (Basic/Containment), and Neutron Reflectors (Basic/Thick).
 */
public class ReactorComponentItem extends Item {
	private static final String TAG_VALUE = "ic2_reactor_val";

	public enum ComponentType {
		// Fuel rods (value = remaining ticks/cycles out of maxValue)
		URANIUM_CELL(Category.FUEL, 10_000, 1, 0, 0, 0, 0, 0, 1.0F),
		DUAL_URANIUM_CELL(Category.FUEL, 10_000, 2, 0, 0, 0, 0, 0, 1.0F),
		QUAD_URANIUM_CELL(Category.FUEL, 10_000, 4, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_REDSTONE(Category.FUEL, 15_000, 2, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_BLAZE(Category.FUEL, 12_000, 3, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_CHARCOAL(Category.FUEL, 20_000, 1, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_ENDER(Category.FUEL, 18_000, 3, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_NETHER_STAR(Category.FUEL, 40_000, 6, 0, 0, 0, 0, 0, 1.0F),

		// Coolant cells (value = stored heat out of maxValue)
		COOLANT_10K(Category.COOLANT, 10_000, 0, 0, 0, 0, 0, 0, 1.0F),
		COOLANT_30K(Category.COOLANT, 30_000, 0, 0, 0, 0, 0, 0, 1.0F),
		COOLANT_60K(Category.COOLANT, 60_000, 0, 0, 0, 0, 0, 0, 1.0F),

		// Heat vents (value = stored heat out of maxValue)
		HEAT_VENT(Category.VENT, 1_000, 0, 6, 0, 0, 0, 0, 1.0F),
		REACTOR_HEAT_VENT(Category.VENT, 1_000, 0, 5, 5, 0, 0, 0, 1.0F),
		OVERCLOCKED_HEAT_VENT(Category.VENT, 1_000, 0, 20, 36, 0, 0, 0, 1.0F),
		COMPONENT_HEAT_VENT(Category.COMPONENT_VENT, 0, 0, 0, 0, 4, 0, 0, 1.0F),

		// Heat exchangers (value = stored heat out of maxValue)
		HEAT_EXCHANGER(Category.EXCHANGER, 2_500, 0, 0, 4, 12, 0, 0, 1.0F),
		ADVANCED_HEAT_EXCHANGER(Category.EXCHANGER, 10_000, 0, 0, 8, 24, 0, 0, 1.0F),

		// Plating (adds max hull heat and dampens meltdown radius)
		REACTOR_PLATING(Category.PLATING, 0, 0, 0, 0, 0, 1_000, 0, 0.95F),
		CONTAINMENT_PLATING(Category.PLATING, 0, 0, 0, 0, 0, 500, 0, 0.90F),

		// Neutron reflectors (value = remaining pulses out of maxValue)
		NEUTRON_REFLECTOR(Category.REFLECTOR, 10_000, 0, 0, 0, 0, 0, 1, 1.0F),
		THICK_NEUTRON_REFLECTOR(Category.REFLECTOR, 40_000, 0, 0, 0, 0, 0, 1, 1.0F),
		IRIDIUM_NEUTRON_REFLECTOR(Category.REFLECTOR, 1_000_000, 0, 0, 0, 0, 0, 2, 1.0F),

		// Stage 11: Full IC2 Classic Reactor Component Suite (Steam/Electric Vents, Balancers, Condensators, Isotopic & Enriched Rods)
		ADVANCED_HEAT_VENT(Category.VENT, 1_000, 0, 12, 0, 0, 0, 0, 1.0F),
		STEAM_VENT(Category.VENT, 1_000, 0, 8, 0, 0, 0, 0, 1.0F),
		STEAM_CORE_VENT(Category.VENT, 1_000, 0, 6, 6, 0, 0, 0, 1.0F),
		STEAM_OVERCLOCKED_VENT(Category.VENT, 1_000, 0, 24, 40, 0, 0, 0, 1.0F),
		STEAM_ADVANCED_VENT(Category.VENT, 1_000, 0, 16, 0, 0, 0, 0, 1.0F),
		ELECTRIC_VENT(Category.VENT, 1_000, 0, 10, 0, 0, 0, 0, 1.0F),
		ELECTRIC_CORE_VENT(Category.VENT, 1_000, 0, 8, 8, 0, 0, 0, 1.0F),
		ELECTRIC_OVERCLOCKED_VENT(Category.VENT, 1_000, 0, 28, 44, 0, 0, 0, 1.0F),
		ELECTRIC_ADVANCED_VENT(Category.VENT, 1_000, 0, 20, 0, 0, 0, 0, 1.0F),
		HEAT_EXCHANGER_CORE(Category.EXCHANGER, 5_000, 0, 0, 72, 0, 0, 0, 1.0F),
		HEAT_EXCHANGER_SPREAD(Category.EXCHANGER, 5_000, 0, 0, 0, 36, 0, 0, 1.0F),
		HEAT_EXCHANGER_BIG(Category.EXCHANGER, 20_000, 0, 0, 16, 48, 0, 0, 1.0F),
		HEAT_BALANCER(Category.EXCHANGER, 4_000, 0, 0, 6, 18, 0, 0, 1.0F),
		HEAT_BALANCER_CORE(Category.EXCHANGER, 6_000, 0, 0, 64, 0, 0, 0, 1.0F),
		HEAT_BALANCER_SPREAD(Category.EXCHANGER, 6_000, 0, 0, 0, 32, 0, 0, 1.0F),
		HEAT_BALANCER_ADVANCED(Category.EXCHANGER, 12_000, 0, 0, 12, 36, 0, 0, 1.0F),
		HEAT_PUMP(Category.VENT, 2_000, 0, 18, 12, 0, 0, 0, 1.0F),
		RSH_CONDENSATOR(Category.COOLANT, 20_000, 0, 0, 0, 0, 0, 0, 1.0F),
		LZH_CONDENSATOR(Category.COOLANT, 100_000, 0, 0, 0, 0, 0, 0, 1.0F),
		HEAT_PACK(Category.PLATING, 0, 0, 0, 0, 0, 250, 0, 1.0F),
		HEAT_CAPACITY_PLATING(Category.PLATING, 0, 0, 0, 0, 0, 2_000, 0, 0.99F),
		HEAT_SPREADER(Category.COMPONENT_VENT, 0, 0, 0, 0, 8, 0, 0, 1.0F),
		URANIUM_ROD_ISOTOPIC(Category.FUEL, 25_000, 1, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_NEAR_DEPLETED(Category.FUEL, 2_000, 1, 0, 0, 0, 0, 0, 1.0F),
		URANIUM_ROD_RE_ENRICHED(Category.FUEL, 12_000, 2, 0, 0, 0, 0, 0, 1.0F),
		DUAL_URANIUM_ROD_REDSTONE(Category.FUEL, 15_000, 4, 0, 0, 0, 0, 0, 1.0F),
		QUAD_URANIUM_ROD_NETHER_STAR(Category.FUEL, 40_000, 12, 0, 0, 0, 0, 0, 1.0F);

		public enum Category {
			FUEL,
			COOLANT,
			VENT,
			COMPONENT_VENT,
			EXCHANGER,
			PLATING,
			REFLECTOR
		}

		public final Category category;
		public final int maxValue;
		public final int rodCount;
		public final int selfCool;
		public final int hullTransfer;
		public final int sideTransfer;
		public final int maxHeatBonus;
		public final int reflectPulses;
		public final float explosionMultiplier;

		ComponentType(
			final Category category,
			final int maxValue,
			final int rodCount,
			final int selfCool,
			final int hullTransfer,
			final int sideTransfer,
			final int maxHeatBonus,
			final int reflectPulses,
			final float explosionMultiplier
		) {
			this.category = category;
			this.maxValue = maxValue;
			this.rodCount = rodCount;
			this.selfCool = selfCool;
			this.hullTransfer = hullTransfer;
			this.sideTransfer = sideTransfer;
			this.maxHeatBonus = maxHeatBonus;
			this.reflectPulses = reflectPulses;
			this.explosionMultiplier = explosionMultiplier;
		}

		public boolean storesHeat() {
			return this.category == Category.COOLANT || this.category == Category.VENT || this.category == Category.EXCHANGER;
		}

		public boolean tracksDurabilityDown() {
			return this.category == Category.FUEL || this.category == Category.REFLECTOR;
		}
	}

	private final ComponentType componentType;

	public ReactorComponentItem(final Properties properties, final ComponentType componentType) {
		super(properties);
		this.componentType = componentType;
	}

	public ComponentType getComponentType() {
		return this.componentType;
	}

	public static int getStoredHeat(final ItemStack stack) {
		if (!(stack.getItem() instanceof ReactorComponentItem comp) || !comp.componentType.storesHeat()) {
			return 0;
		}
		return Mth.clamp(EuItemHelper.getCustomInt(stack, TAG_VALUE, 0), 0, comp.componentType.maxValue);
	}

	public static boolean alterHeat(final ItemStack stack, final int delta) {
		if (!(stack.getItem() instanceof ReactorComponentItem comp) || !comp.componentType.storesHeat()) {
			return false;
		}
		int next = getStoredHeat(stack) + delta;
		if (next >= comp.componentType.maxValue) {
			return true; // Melted!
		}
		EuItemHelper.setCustomInt(stack, TAG_VALUE, Math.max(0, next));
		return false;
	}

	public static int getRemainingCycles(final ItemStack stack) {
		if (!(stack.getItem() instanceof ReactorComponentItem comp) || !comp.componentType.tracksDurabilityDown()) {
			return 0;
		}
		return Mth.clamp(EuItemHelper.getCustomInt(stack, TAG_VALUE, comp.componentType.maxValue), 0, comp.componentType.maxValue);
	}

	public static boolean consumeCycle(final ItemStack stack, final int amount) {
		if (!(stack.getItem() instanceof ReactorComponentItem comp) || !comp.componentType.tracksDurabilityDown()) {
			return false;
		}
		int rem = getRemainingCycles(stack) - amount;
		if (rem <= 0) {
			return true; // Depleted!
		}
		EuItemHelper.setCustomInt(stack, TAG_VALUE, rem);
		return false;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		if (this.componentType.storesHeat()) {
			return getStoredHeat(stack) > 0;
		}
		if (this.componentType.tracksDurabilityDown()) {
			return getRemainingCycles(stack) < this.componentType.maxValue;
		}
		return false;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		if (this.componentType.maxValue <= 0) {
			return 0;
		}
		float ratio = this.componentType.storesHeat()
			? 1.0F - ((float) getStoredHeat(stack) / (float) this.componentType.maxValue)
			: ((float) getRemainingCycles(stack) / (float) this.componentType.maxValue);
		return Math.round(Mth.clamp(ratio, 0.0F, 1.0F) * 13.0F);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		if (this.componentType.storesHeat()) {
			float heatRatio = (float) getStoredHeat(stack) / (float) Math.max(1, this.componentType.maxValue);
			return Mth.hsvToRgb(Math.max(0.0F, 0.33F * (1.0F - heatRatio)), 0.9F, 0.95F);
		}
		float remRatio = (float) getRemainingCycles(stack) / (float) Math.max(1, this.componentType.maxValue);
		return Mth.hsvToRgb(0.33F * remRatio, 0.85F, 0.95F);
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		if (this.componentType.tracksDurabilityDown()) {
			tooltipAdder.accept(Component.literal(
				String.format("%,d / %,d cycles", getRemainingCycles(stack), this.componentType.maxValue)
			).withStyle(ChatFormatting.GREEN));
		} else if (this.componentType.storesHeat()) {
			tooltipAdder.accept(Component.literal(
				String.format("Heat: %,d / %,d", getStoredHeat(stack), this.componentType.maxValue)
			).withStyle(ChatFormatting.GOLD));
		} else if (this.componentType.category == ComponentType.Category.PLATING) {
			tooltipAdder.accept(Component.literal(
				String.format("+%,d Max Hull Heat", this.componentType.maxHeatBonus)
			).withStyle(ChatFormatting.AQUA));
		} else if (this.componentType.category == ComponentType.Category.COMPONENT_VENT) {
			tooltipAdder.accept(Component.literal("Cools 4 adjacent components (-4 heat/s each)").withStyle(ChatFormatting.AQUA));
		}
	}
}
