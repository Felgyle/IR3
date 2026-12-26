package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Classic IC2 Construction Foam Sprayer: sprays a 3x3 patch of {@code ir:construction_foam} on right-click,
 * consuming 1 {@code ir:cf_pellet} from player inventory per spray!
 */
public class CfSprayerItem extends Item {
	public CfSprayerItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		boolean creative = player.getAbilities().instabuild;
		ItemStack pelletStack = ItemStack.EMPTY;
		if (!creative) {
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack candidate = player.getInventory().getItem(i);
				if (candidate.is(Ic2Items.CF_PELLET)) {
					pelletStack = candidate;
					break;
				}
			}
			if (pelletStack.isEmpty()) {
				return InteractionResult.FAIL;
			}
		}

		Direction face = context.getClickedFace();
		BlockPos center = context.getClickedPos().relative(face);
		int placed = 0;
		if (!level.isClientSide()) {
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					BlockPos target = switch (face.getAxis()) {
						case X -> center.offset(0, a, b);
						case Y -> center.offset(a, 0, b);
						case Z -> center.offset(a, b, 0);
					};
					if (level.getBlockState(target).isAir()) {
						level.setBlock(target, Ic2Blocks.CONSTRUCTION_FOAM.defaultBlockState(), Block.UPDATE_ALL);
						placed++;
					}
				}
			}
			if (placed > 0) {
				if (!creative) {
					pelletStack.shrink(1);
				}
				level.playSound(null, center, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.85F, 1.15F);
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.SUCCESS;
	}
}
