package com.felgyle.ir.ic2.item;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Nano Saber (160,000 EU, MV):
 * - Right-click toggles blade ON/OFF (with glowing green animated model & powerup sound!).
 * - While ON: drains 3 EU/tick (60 EU/s), deals devastating 20 attack damage, cuts cobwebs instantly.
 * - Automatically powers down if EU is depleted.
 */
public class NanoSaberItem extends Item implements IElectricItem {
	private static final String TAG_ACTIVE = "ic2_saber_active";
	private static final Identifier DAMAGE_MOD_ID = IndustrialReNew.id("nano_saber_damage");
	private static final Identifier SPEED_MOD_ID = IndustrialReNew.id("nano_saber_speed");

	public static final int MAX_EU = 160_000;
	public static final int DRAIN_PER_TICK = 3;
	public static final int COST_PER_HIT = 400;

	public NanoSaberItem(final Properties properties) {
		super(properties);
	}

	public static boolean isActive(final ItemStack stack) {
		return EuItemHelper.getCustomBool(stack, TAG_ACTIVE);
	}

	public static void setActive(final ItemStack stack, final boolean active) {
		EuItemHelper.setCustomBool(stack, TAG_ACTIVE, active);
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(active), List.of(), List.of()));
		double damage = active ? 19.0D : 3.0D; // +1 base fist = 20.0 active, 4.0 inactive
		ItemAttributeModifiers modifiers = ItemAttributeModifiers.builder()
			.add(
				Attributes.ATTACK_DAMAGE,
				new AttributeModifier(DAMAGE_MOD_ID, damage, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.MAINHAND
			)
			.add(
				Attributes.ATTACK_SPEED,
				new AttributeModifier(SPEED_MOD_ID, -2.2D, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.MAINHAND
			)
			.build();
		stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return MAX_EU;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return EuTier.MV;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return 512;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return false;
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
	public float getDestroySpeed(final ItemStack stack, final BlockState state) {
		if (isActive(stack) && state.is(Blocks.COBWEB)) {
			return 20.0F;
		}
		return 1.0F;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean currentlyActive = isActive(stack);
		if (!currentlyActive && !player.getAbilities().instabuild && EuItemHelper.getEu(stack) < 200) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			boolean next = !currentlyActive;
			setActive(stack, next);
			if (next) {
				level.playSound(null, player.blockPosition(), Ic2Sounds.NANOSABER_POWERUP, SoundSource.PLAYERS, 0.9F, 1.0F);
			} else {
				level.playSound(null, player.blockPosition(), Ic2Sounds.NANOSABER_IDLE, SoundSource.PLAYERS, 0.5F, 0.7F);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void inventoryTick(final ItemStack stack, final ServerLevel level, final Entity entity, final EquipmentSlot slot) {
		if (!isActive(stack)) {
			return;
		}
		boolean creative = entity instanceof Player p && p.getAbilities().instabuild;
		if (!creative && !EuItemHelper.useEu(stack, DRAIN_PER_TICK)) {
			setActive(stack, false);
		}
	}

	@Override
	public void hurtEnemy(final ItemStack stack, final LivingEntity target, final LivingEntity attacker) {
		if (isActive(stack) && attacker.level() instanceof ServerLevel serverLevel) {
			boolean creative = attacker instanceof Player p && p.getAbilities().instabuild;
			if (!creative && !EuItemHelper.useEu(stack, COST_PER_HIT)) {
				setActive(stack, false);
			}
			int pick = serverLevel.getRandom().nextInt(3);
			SoundEvent swing = pick == 0 ? Ic2Sounds.NANOSABER_SWING_1 : (pick == 1 ? Ic2Sounds.NANOSABER_SWING_2 : Ic2Sounds.NANOSABER_SWING_3);
			serverLevel.playSound(null, attacker.blockPosition(), swing, SoundSource.PLAYERS, 0.85F, 1.0F);
		}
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
		boolean active = isActive(stack);
		tooltipAdder.accept(Component.translatable(
			active ? "message.ir.ic2.saber_active" : "message.ir.ic2.saber_inactive"
		).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}
}
