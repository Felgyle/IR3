package com.felgyle.ir.ic2.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Tube Configurator: configures IC2 Transport Tubes & Fluid Pipes (cycles Teleport channels,
 * toggles Whitelist/Blacklist filter mode, and inspects fluid pressure!).
 */
public class TubeConfiguratorItem extends Item {
	public TubeConfiguratorItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (player == null) return InteractionResult.PASS;
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof Ic2TransportTubeBlockEntity tube) {
			if (!level.isClientSide()) {
				if (tube.getTubeType() == TubeType.TELEPORT) {
					tube.cycleChannel();
				} else if (tube.getTubeType().hasFilterGui()) {
					tube.toggleFilterMode();
				}
				player.sendOverlayMessage(tube.getStatusMessage());
			}
			return InteractionResult.SUCCESS;
		}
		if (be instanceof Ic2FluidPipeBlock.Be pipe) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(pipe.getEuReaderReport());
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
