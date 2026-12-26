package com.felgyle.ir.ic2.entity;

import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * Placeable EU Energy Minecart item preserving stored EU between inventory and rail entity.
 */
public class Ic2EnergyMinecartItem extends Item implements IElectricItem {
	private final Ic2EnergyMinecartEntity.CartTier cartTier;
	private final Supplier<EntityType<Ic2EnergyMinecartEntity>> entityType;

	public Ic2EnergyMinecartItem(
		final Properties properties,
		final Ic2EnergyMinecartEntity.CartTier cartTier,
		final Supplier<EntityType<Ic2EnergyMinecartEntity>> entityType
	) {
		super(properties);
		this.cartTier = cartTier;
		this.entityType = entityType;
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.cartTier.capacity;
	}

	@Override
	public com.felgyle.ir.ic2.energy.EuTier getTier(final ItemStack stack) {
		return this.cartTier.tier;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.cartTier.transfer;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return true;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return EuItemHelper.getEu(stack) > 0;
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
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!state.is(BlockTags.RAILS)) {
			return InteractionResult.FAIL;
		}
		ItemStack stack = context.getItemInHand();
		if (level instanceof ServerLevel serverLevel) {
			RailShape shape = state.getBlock() instanceof BaseRailBlock rail ? state.getValue(rail.getShapeProperty()) : RailShape.NORTH_SOUTH;
			double yOff = shape.isSlope() ? 0.5 : 0.0;
			Ic2EnergyMinecartEntity cart = AbstractMinecart.createMinecart(
				serverLevel,
				pos.getX() + 0.5,
				pos.getY() + 0.0625 + yOff,
				pos.getZ() + 0.5,
				this.entityType.get(),
				EntitySpawnReason.DISPENSER,
				stack,
				context.getPlayer()
			);
			if (cart != null) {
				cart.setStoredEu(EuItemHelper.getEu(stack));
				serverLevel.addFreshEntity(cart);
				stack.shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay display,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		tooltipAdder.accept(Component.literal("Tier: " + this.cartTier.tier.shortName() + " | Rail EU Transport").withStyle(ChatFormatting.GRAY));
	}
}
