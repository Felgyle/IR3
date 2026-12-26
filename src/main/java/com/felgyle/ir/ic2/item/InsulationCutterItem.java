package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.block.Ic2CableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Insulation Cutter:
 * - Right-click an insulated cable in-world to strip 1 layer of rubber insulation (drops {@code ir:rubber}!).
 * - Also used in cable crafting recipes.
 */
public class InsulationCutterItem extends Item {
	public InsulationCutterItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();
		if (player == null || !(state.getBlock() instanceof Ic2CableBlock cableBlock)) {
			return InteractionResult.PASS;
		}
		Block stripped = cableBlock.getCableType().strippedVariant();
		if (stripped == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			BlockState next = Ic2CableBlock.copyConnections(state, stripped.defaultBlockState());
			level.setBlock(pos, next, Block.UPDATE_ALL);
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Ic2Items.RUBBER)));
			level.playSound(null, pos, Ic2Sounds.CUTTER, SoundSource.BLOCKS, 0.85F, 1.0F);
			if (!player.getAbilities().instabuild) {
				EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
				context.getItemInHand().hurtAndBreak(1, player, slot);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
