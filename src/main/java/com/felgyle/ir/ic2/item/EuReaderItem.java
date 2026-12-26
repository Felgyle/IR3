package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.energy.IEuInspectable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Classic IC2 EU-Reader: right-click any IC2 cable, generator, storage, transformer, or machine
 * to view live EU/t flow, energy storage, and voltage tier.
 */
public class EuReaderItem extends Item {
	public EuReaderItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		BlockEntity be = level.getBlockEntity(pos);
		if (player != null && be instanceof IEuInspectable inspectable) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(inspectable.getEuReaderReport());
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
