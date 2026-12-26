package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * IC2 Classic Painter:
 * - Shift+Right-Click in air cycles through all 16 Dye Colors!
 * - Right-Click any Construction Foam Wall (ir:cf_wall or any colored CF wall) to paint it!
 * - Right-Click Pixel Foam (ir:pixel_foam) to cycle through all 12 classic Pixel Foam pixel-art designs!
 */
public class PainterItem extends Item {
	private static final String TAG_COLOR = "ic2_painter_color";

	public PainterItem(final Properties properties) {
		super(properties);
	}

	public static DyeColor getColor(final ItemStack stack) {
		int idx = Math.floorMod(EuItemHelper.getCustomInt(stack, TAG_COLOR, 0), DyeColor.values().length);
		return DyeColor.values()[idx];
	}

	public static void setColor(final ItemStack stack, final DyeColor color) {
		EuItemHelper.setCustomInt(stack, TAG_COLOR, color.ordinal());
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			if (!level.isClientSide()) {
				DyeColor[] all = DyeColor.values();
				DyeColor next = all[(getColor(stack).ordinal() + 1) % all.length];
				setColor(stack, next);
				player.sendOverlayMessage(Component.literal("Painter Color: " + next.getName()).withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		ItemStack stack = context.getItemInHand();

		if (state.getBlock() instanceof Ic2PixelFoamBlock) {
			if (!level.isClientSide()) {
				int next = (state.getValue(Ic2PixelFoamBlock.PATTERN) + 1) % Ic2PixelFoamBlock.PATTERN_COUNT;
				level.setBlock(pos, state.setValue(Ic2PixelFoamBlock.PATTERN, next), Block.UPDATE_ALL);
				level.playSound(null, pos, Ic2Sounds.PAINTER, SoundSource.BLOCKS, 0.85F, 1.0F);
				if (context.getPlayer() != null) {
					context.getPlayer().sendOverlayMessage(Component.literal("Pixel Foam Pattern #" + (next + 1) + "/" + Ic2PixelFoamBlock.PATTERN_COUNT));
				}
			}
			return InteractionResult.SUCCESS;
		}

		if (Ic2Blocks.isCfWallBlock(state.getBlock())) {
			if (!level.isClientSide()) {
				DyeColor color = getColor(stack);
				Block painted = Ic2Blocks.coloredCfWall(color);
				if (state.getBlock() != painted) {
					level.setBlock(pos, painted.defaultBlockState(), Block.UPDATE_ALL);
					level.playSound(null, pos, Ic2Sounds.PAINTER, SoundSource.BLOCKS, 0.85F, 1.0F);
				}
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final TooltipDisplay disp, final Consumer<Component> out, final TooltipFlag flag) {
		out.accept(Component.literal("Color: " + getColor(stack).getName() + " (Shift+RMB to cycle)").withStyle(ChatFormatting.AQUA));
	}
}
