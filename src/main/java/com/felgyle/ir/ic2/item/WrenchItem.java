package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Bronze Wrench:
 * - Right-click an IC2 machine/storage/transformer: rotates it toward the clicked face.
 * - Shift + Right-click: safely dismantles and drops the intact machine block!
 */
public class WrenchItem extends Item {
	public WrenchItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();
		if (player == null || !(state.getBlock() instanceof IWrenchable wrenchable)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			boolean acted;
			if (player.isShiftKeyDown()) {
				acted = wrenchable.wrenchDismantle(level, pos, state, player);
			} else {
				Direction targetDir = context.getClickedFace();
				if (wrenchable.wrenchCanSetFacing(level, pos, state, targetDir, player)) {
					acted = wrenchable.wrenchSetFacing(level, pos, state, targetDir, player);
				} else {
					acted = wrenchable.wrenchSetFacing(level, pos, state, targetDir.getOpposite(), player);
				}
			}
			if (acted) {
				level.playSound(null, pos, Ic2Sounds.WRENCH, SoundSource.BLOCKS, 0.9F, 0.95F + level.getRandom().nextFloat() * 0.1F);
				if (!player.getAbilities().instabuild) {
					EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
					context.getItemInHand().hurtAndBreak(1, player, slot);
				}
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.SUCCESS;
	}
}
