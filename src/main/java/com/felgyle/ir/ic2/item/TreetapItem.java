package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.world.level.block.RubberSapLogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Treetap adapted directly to Industrial ReNew's native Hevea sap log ({@code ir:rubber_log_sap}).
 * Extracts 1-3 {@code ir:rubber_resin} on right-click with authentic IC2 treetap sound!
 */
public class TreetapItem extends Item {
	public TreetapItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!state.is(ModBlocks.RUBBER_LOG_SAP)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			Direction dropSide = state.hasProperty(RubberSapLogBlock.FACING) ? state.getValue(RubberSapLogBlock.FACING) : context.getClickedFace();
			int count = 1 + serverLevel.getRandom().nextInt(3);
			double dx = pos.getX() + 0.5 + dropSide.getStepX() * 0.65;
			double dy = pos.getY() + 0.5 + dropSide.getStepY() * 0.65;
			double dz = pos.getZ() + 0.5 + dropSide.getStepZ() * 0.65;
			ItemEntity resinDrop = new ItemEntity(serverLevel, dx, dy, dz, new ItemStack(ModItems.RUBBER_RESIN, count));
			resinDrop.setDeltaMovement(
				dropSide.getStepX() * 0.14 + (serverLevel.getRandom().nextDouble() - 0.5) * 0.06,
				0.18,
				dropSide.getStepZ() * 0.14 + (serverLevel.getRandom().nextDouble() - 0.5) * 0.06
			);
			serverLevel.addFreshEntity(resinDrop);
			serverLevel.playSound(null, pos, Ic2Sounds.TREETAP, SoundSource.BLOCKS, 0.9F, 0.95F + serverLevel.getRandom().nextFloat() * 0.1F);
			serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), dx, dy, dz, 8, 0.12, 0.12, 0.12, 0.04);

			// 25% classic chance the resin spot stays wet for one more tap; otherwise turns into dry rubber log
			if (serverLevel.getRandom().nextInt(4) != 0) {
				BlockState dryLog = ModBlocks.RUBBER_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
				serverLevel.setBlock(pos, dryLog, Block.UPDATE_ALL);
			}

			Player player = context.getPlayer();
			if (player != null && !player.getAbilities().instabuild) {
				EquipmentSlot slot = context.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
				context.getItemInHand().hurtAndBreak(1, player, slot);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
