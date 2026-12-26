package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * IC2 Classic Industrial Information Monitor:
 * Right-click with any {@link Ic2MonitorCardItem} to install it and display live Energy, Reactor,
 * Inventory, Activity, Time, or TPS telemetry (Shift+Right-Click with empty hand retrieves the card).
 */
public class Ic2MonitorBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2MonitorBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hit
	) {
		if (stack.getItem() instanceof Ic2MonitorCardItem && level.getBlockEntity(pos) instanceof Be be) {
			if (!level.isClientSide()) {
				ItemStack prev = be.swapCard(stack.copyWithCount(1));
				if (!player.isCreative()) stack.shrink(1);
				if (!prev.isEmpty()) player.getInventory().placeItemBackInInventory(prev, Prediction.SERVER_ONLY);
				level.setBlock(pos, state.setValue(ACTIVE, true), Block.UPDATE_ALL);
				player.sendOverlayMessage(be.buildTelemetry((ServerLevel) level));
			}
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof Be be) {
			if (player.isShiftKeyDown() && !be.getCard().isEmpty()) {
				ItemStack removed = be.swapCard(ItemStack.EMPTY);
				player.getInventory().placeItemBackInInventory(removed, Prediction.SERVER_ONLY);
				level.setBlock(pos, state.setValue(ACTIVE, false), Block.UPDATE_ALL);
				player.sendOverlayMessage(Component.literal("Removed Monitor Card").withStyle(ChatFormatting.YELLOW));
			} else {
				player.sendOverlayMessage(be.buildTelemetry(sl));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Be be && !be.getCard().isEmpty()) {
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.getCard().copy()));
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity {
		private ItemStack card = ItemStack.EMPTY;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.MONITOR, pos, state);
		}

		public ItemStack getCard() {
			return this.card;
		}

		public ItemStack swapCard(final ItemStack next) {
			ItemStack old = this.card;
			this.card = next;
			this.setChanged();
			return old;
		}

		public Component buildTelemetry(final ServerLevel level) {
			if (!(this.card.getItem() instanceof Ic2MonitorCardItem cardItem)) {
				return Component.literal("Industrial Monitor | No Card Installed").withStyle(ChatFormatting.GRAY);
			}
			BlockPos target = Ic2MonitorCardItem.getBoundPos(this.card);
			if (target == null) {
				target = this.worldPosition.relative(this.getBlockState().getValue(FACING).getOpposite());
			}
			return switch (cardItem.getKind()) {
				case TIME -> {
					long dayTime = level.getOverworldClockTime() % 24000L;
					int hours = (int) ((dayTime / 1000L + 6) % 24);
					int mins = (int) ((dayTime % 1000L) * 60 / 1000);
					yield Component.literal(String.format("Monitor [Time]: %02d:%02d", hours, mins)).withStyle(ChatFormatting.AQUA);
				}
				case LAG -> {
					float mspt = level.getServer().getCurrentSmoothedTickTime();
					float tps = Math.min(20.0F, 1000.0F / Math.max(1.0F, mspt));
					yield Component.literal(String.format("Monitor [TPS]: %.1f TPS (%.1f mspt)", tps, mspt)).withStyle(ChatFormatting.GREEN);
				}
				case TEXT -> Component.literal("Monitor [Text]: " + this.card.getHoverName().getString()).withStyle(ChatFormatting.YELLOW);
				case REACTOR -> {
					if (level.getBlockEntity(target) instanceof Ic2ReactorBlockEntity r) {
						yield Component.literal(String.format("Monitor [Reactor]: %d EU/t | Heat %d", r.getOutputEuPerTick(), r.getHullHeat())).withStyle(ChatFormatting.GOLD);
					}
					yield Component.literal("Monitor [Reactor]: No reactor at " + target.toShortString()).withStyle(ChatFormatting.RED);
				}
				case INVENTORY -> {
					if (level.getBlockEntity(target) instanceof Container c) {
						int used = 0;
						for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) used++;
						yield Component.literal("Monitor [Inventory]: " + used + " / " + c.getContainerSize() + " slots used").withStyle(ChatFormatting.GREEN);
					}
					yield Component.literal("Monitor [Inventory]: No container at " + target.toShortString()).withStyle(ChatFormatting.RED);
				}
				case DETECTOR -> {
					int sig = level.getBestNeighborSignal(target);
					yield Component.literal("Monitor [Detector]: Redstone " + sig + "/15").withStyle(sig > 0 ? ChatFormatting.RED : ChatFormatting.GRAY);
				}
				case ENERGY, ACTIVITY, PROGRESS -> {
					if (level.getBlockEntity(target) instanceof IEuInspectable ins) {
						yield Component.literal("Monitor: ").withStyle(ChatFormatting.AQUA).append(ins.getEuReaderReport());
					}
					yield Component.literal("Monitor [" + cardItem.getKind().name() + "]: Target " + target.toShortString()).withStyle(ChatFormatting.YELLOW);
				}
			};
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.card = input.read("Card", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			if (!this.card.isEmpty()) {
				output.store("Card", ItemStack.OPTIONAL_CODEC, this.card);
			}
		}
	}
}
