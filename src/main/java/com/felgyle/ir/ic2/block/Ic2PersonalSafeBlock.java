package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2PersonalSafeMenu;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Personal Safe (54 slots, explosion-proof, locked to placing player's UUID!).
 */
public class Ic2PersonalSafeBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	public Ic2PersonalSafeBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final @Nullable LivingEntity placer,
		final ItemStack stack
	) {
		if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof Ic2PersonalSafeBlockEntity be) {
			be.setOwner(player);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2PersonalSafeBlockEntity be) {
			if (be.canAccess(player)) {
				player.openMenu(be);
			} else {
				player.sendOverlayMessage(Component.translatable("message.ir.ic2.personal_locked", be.getOwnerName()).withStyle(ChatFormatting.RED));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof Ic2PersonalSafeBlockEntity be && !be.canAccess(player)) {
			return 0.0F;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	public boolean wrenchCanSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		return newFacing.getAxis().isHorizontal()
			&& state.getValue(FACING) != newFacing
			&& level.getBlockEntity(pos) instanceof Ic2PersonalSafeBlockEntity be
			&& be.canAccess(player);
	}

	@Override
	public boolean wrenchSetFacing(final Level level, final BlockPos pos, final BlockState state, final Direction newFacing, final Player player) {
		if (wrenchCanSetFacing(level, pos, state, newFacing, player)) {
			level.setBlock(pos, state.setValue(FACING, newFacing), Block.UPDATE_ALL);
			return true;
		}
		return false;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2PersonalSafeBlockEntity be) {
			if (!be.canAccess(player)) {
				return false;
			}
			Containers.dropContents(level, pos, be);
		}
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2PersonalSafeBlockEntity(pos, state);
	}

	public static class Ic2PersonalSafeBlockEntity extends BaseContainerBlockEntity {
		public static final int CONTAINER_SIZE = 54;
		private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		private String ownerUuid = "";
		private String ownerName = "";

		public Ic2PersonalSafeBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.PERSONAL_SAFE, pos, state);
		}

		public void setOwner(final Player player) {
			this.ownerUuid = player.getUUID().toString();
			this.ownerName = player.getName().getString();
			this.setChanged();
		}

		public String getOwnerName() {
			return this.ownerName.isEmpty() ? "?" : this.ownerName;
		}

		public boolean canAccess(final Player player) {
			if (this.ownerUuid.isEmpty() || player.getAbilities().instabuild) {
				return true;
			}
			return this.ownerUuid.equals(player.getUUID().toString());
		}

		@Override
		public int getContainerSize() {
			return CONTAINER_SIZE;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.personal_safe");
		}

		@Override
		protected NonNullList<ItemStack> getItems() {
			return this.items;
		}

		@Override
		protected void setItems(final NonNullList<ItemStack> items) {
			this.items = items;
		}

		@Override
		protected AbstractContainerMenu createMenu(final int containerId, final Inventory playerInventory) {
			return new Ic2PersonalSafeMenu(containerId, playerInventory, this);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.ownerUuid = input.getStringOr("OwnerUuid", "");
			this.ownerName = input.getStringOr("OwnerName", "");
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putString("OwnerUuid", this.ownerUuid);
			output.putString("OwnerName", this.ownerName);
		}
	}
}
