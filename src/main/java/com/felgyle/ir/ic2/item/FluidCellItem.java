package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Classic IC2 Tin Fluid Cell (Empty / Water / Lava): scoops source blocks on right-click and fuels
 * Geothermal Generators & Water Mills!
 */
public class FluidCellItem extends Item {
	public enum Content {
		EMPTY,
		WATER,
		LAVA
	}

	private final Content content;

	public FluidCellItem(final Properties properties, final Content content) {
		super(properties);
		this.content = content;
	}

	public Content getContent() {
		return this.content;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (this.content != Content.EMPTY) {
			return InteractionResult.PASS;
		}
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		if (!level.mayInteract(player, pos)) {
			return InteractionResult.PASS;
		}
		FluidState fluid = level.getFluidState(pos);
		Item filledItem = null;
		if (fluid.is(Fluids.WATER) && fluid.isSource()) {
			filledItem = Ic2Items.WATER_CELL;
		} else if (fluid.is(Fluids.LAVA) && fluid.isSource()) {
			filledItem = Ic2Items.LAVA_CELL;
		}
		if (filledItem == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
			level.playSound(
				null,
				pos,
				filledItem == Ic2Items.LAVA_CELL ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL,
				SoundSource.BLOCKS,
				1.0F,
				1.0F
			);
			ItemStack held = player.getItemInHand(hand);
			ItemStack filled = new ItemStack(filledItem);
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
			}
			if (held.isEmpty()) {
				player.setItemInHand(hand, filled);
			} else if (!player.getInventory().add(filled)) {
				level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY() + 0.5D, player.getZ(), filled));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
