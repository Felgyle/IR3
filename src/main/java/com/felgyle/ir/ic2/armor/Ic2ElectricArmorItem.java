package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.item.IModeSwitchable;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Unified EU-powered armor, power pack, jetpack, and visor item for IC2 Classic Stage 2:
 * - Power Packs: BatPack, LapPack, Quantum Pack (continuously charge electric tools in inventory)
 * - Electric Jetpack & Quantum Jetplate (real IC2 thrust + toggleable Hover Mode)
 * - Nightvision Goggles, NanoSuit (90% EU absorption), QuantumSuit (100% EU absorption + superpowers)
 */
public class Ic2ElectricArmorItem extends Item implements IElectricItem, IModeSwitchable {
	public static final String TAG_HOVER = "ic2_hover";
	public static final String TAG_NIGHTVISION = "ic2_nightvision";

	public enum Kind {
		BATPACK(EquipmentSlot.CHEST, 60_000, EuTier.LV, 128, true, 64, false, false, 0.0F, 0),
		LAPPACK(EquipmentSlot.CHEST, 300_000, EuTier.MV, 512, true, 256, false, false, 0.0F, 0),
		QUANTUM_PACK(EquipmentSlot.CHEST, 2_000_000, EuTier.HV, 2048, true, 1024, false, false, 0.0F, 0),
		ELECTRIC_JETPACK(EquipmentSlot.CHEST, 30_000, EuTier.LV, 100, false, 0, true, false, 0.0F, 0),
		NUCLEAR_JETPACK(EquipmentSlot.CHEST, 300_000, EuTier.HV, 512, false, 0, true, false, 0.10F, 600),
		COMPACTED_JETPACK(EquipmentSlot.CHEST, 60_000, EuTier.LV, 128, false, 0, true, false, 0.05F, 800),
		COMPACTED_ELECTRIC_JETPACK(EquipmentSlot.CHEST, 120_000, EuTier.MV, 256, false, 0, true, false, 0.08F, 700),
		COMPACTED_NUCLEAR_JETPACK(EquipmentSlot.CHEST, 500_000, EuTier.HV, 1024, false, 0, true, false, 0.15F, 600),
		NIGHTVISION_GOGGLES(EquipmentSlot.HEAD, 100_000, EuTier.LV, 100, false, 0, false, true, 0.0F, 0),
		NANO_HELMET(EquipmentSlot.HEAD, 1_000_000, EuTier.HV, 1000, false, 0, false, true, 0.15F, 800),
		NANO_BODYARMOR(EquipmentSlot.CHEST, 1_000_000, EuTier.HV, 1000, false, 0, false, false, 0.35F, 800),
		NANO_LEGGINGS(EquipmentSlot.LEGS, 1_000_000, EuTier.HV, 1000, false, 0, false, false, 0.25F, 800),
		NANO_BOOTS(EquipmentSlot.FEET, 1_000_000, EuTier.HV, 1000, false, 0, false, false, 0.15F, 800),
		QUANTUM_HELMET(EquipmentSlot.HEAD, 10_000_000, EuTier.EV, 10_000, false, 0, false, true, 0.18F, 1000),
		QUANTUM_BODYARMOR(EquipmentSlot.CHEST, 10_000_000, EuTier.EV, 10_000, false, 0, false, false, 0.40F, 1000),
		QUANTUM_JETPLATE(EquipmentSlot.CHEST, 10_000_000, EuTier.EV, 10_000, true, 2048, true, false, 0.40F, 1000),
		QUANTUM_LEGGINGS(EquipmentSlot.LEGS, 10_000_000, EuTier.EV, 10_000, false, 0, false, false, 0.24F, 1000),
		QUANTUM_BOOTS(EquipmentSlot.FEET, 10_000_000, EuTier.EV, 10_000, false, 0, false, false, 0.18F, 1000);

		final EquipmentSlot slot;
		final int maxEu;
		final EuTier tier;
		final int transferLimit;
		final boolean providesInventoryCharge;
		final int chargeRatePerTick;
		final boolean hasJetpack;
		final boolean hasNightVision;
		final float damageAbsorptionRatio;
		final int euPerDamage;

		Kind(
			final EquipmentSlot slot,
			final int maxEu,
			final EuTier tier,
			final int transferLimit,
			final boolean providesInventoryCharge,
			final int chargeRatePerTick,
			final boolean hasJetpack,
			final boolean hasNightVision,
			final float damageAbsorptionRatio,
			final int euPerDamage
		) {
			this.slot = slot;
			this.maxEu = maxEu;
			this.tier = tier;
			this.transferLimit = transferLimit;
			this.providesInventoryCharge = providesInventoryCharge;
			this.chargeRatePerTick = chargeRatePerTick;
			this.hasJetpack = hasJetpack;
			this.hasNightVision = hasNightVision;
			this.damageAbsorptionRatio = damageAbsorptionRatio;
			this.euPerDamage = euPerDamage;
		}

		public EquipmentSlot slot() {
			return this.slot;
		}

		public boolean isQuantum() {
			return this == QUANTUM_HELMET || this == QUANTUM_BODYARMOR || this == QUANTUM_JETPLATE
				|| this == QUANTUM_LEGGINGS || this == QUANTUM_BOOTS;
		}

		public boolean isNano() {
			return this == NANO_HELMET || this == NANO_BODYARMOR || this == NANO_LEGGINGS || this == NANO_BOOTS;
		}

		public boolean hasJetpack() {
			return this.hasJetpack;
		}

		public boolean hasNightVision() {
			return this.hasNightVision;
		}

		public boolean providesInventoryCharge() {
			return this.providesInventoryCharge;
		}

		public int chargeRatePerTick() {
			return this.chargeRatePerTick;
		}

		public float damageAbsorptionRatio() {
			return this.damageAbsorptionRatio;
		}

		public int euPerDamage() {
			return this.euPerDamage;
		}
	}

	private final Kind kind;

	public Ic2ElectricArmorItem(final Properties properties, final Kind kind) {
		super(properties);
		this.kind = kind;
	}

	public Kind getKind() {
		return this.kind;
	}

	public static boolean isHoverMode(final ItemStack stack) {
		return EuItemHelper.getCustomBool(stack, TAG_HOVER);
	}

	public static void setHoverMode(final ItemStack stack, final boolean hover) {
		EuItemHelper.setCustomBool(stack, TAG_HOVER, hover);
	}

	public static boolean isNightVisionEnabled(final ItemStack stack) {
		return EuItemHelper.getCustomBool(stack, TAG_NIGHTVISION);
	}

	public static void setNightVisionEnabled(final ItemStack stack, final boolean enabled) {
		EuItemHelper.setCustomBool(stack, TAG_NIGHTVISION, enabled);
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.kind.maxEu;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return this.kind.tier;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.kind.transferLimit;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return this.kind.providesInventoryCharge;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return EuItemHelper.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return EuItemHelper.getBarColor(stack);
	}

	@Override
	public void switchMode(final ServerPlayer player, final ItemStack stack) {
		if (!this.kind.hasJetpack) {
			return;
		}
		boolean next = !isHoverMode(stack);
		setHoverMode(stack, next);
		player.sendOverlayMessage(Component.translatable(
			next ? "message.ir.ic2.hover_on" : "message.ir.ic2.hover_off"
		).withStyle(next ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		if (this.kind.hasJetpack) {
			boolean hover = isHoverMode(stack);
			tooltipAdder.accept(Component.translatable(
				hover ? "message.ir.ic2.hover_on" : "message.ir.ic2.hover_off"
			).withStyle(hover ? ChatFormatting.AQUA : ChatFormatting.GRAY));
		}
		if (this.kind.hasNightVision) {
			boolean nv = isNightVisionEnabled(stack);
			tooltipAdder.accept(Component.translatable(
				nv ? "message.ir.ic2.nv_on" : "message.ir.ic2.nv_off"
			).withStyle(nv ? ChatFormatting.GREEN : ChatFormatting.GRAY));
		}
		if (this.kind.providesInventoryCharge) {
			tooltipAdder.accept(Component.translatable("tooltip.ir.ic2.charges_inventory", this.kind.chargeRatePerTick).withStyle(ChatFormatting.GRAY));
		}
		var mods = Ic2ArmorModuleItem.getInstalledModules(stack);
		if (!mods.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			for (var m : mods) {
				if (!sb.isEmpty()) sb.append(", ");
				sb.append(Component.translatable("item.ir." + m.id()).getString());
			}
			tooltipAdder.accept(Component.literal("Modules: " + sb).withStyle(ChatFormatting.AQUA));
		}
	}
}
