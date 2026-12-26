package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2TradeOMatMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Trade-O-Mat automated vending block:
 * - Slot 0: Demand template (owner sets price)
 * - Slot 1: Offer template (owner sets goods sold)
 * - Slot 2: Customer input (pay here)
 * - Slot 3: Customer output (receive goods here)
 * - Slots 4..21: Internal stock & revenue storage (owner-managed!)
 */
public class Ic2TradeOMatBlock extends Block implements EntityBlock, IWrenchable {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	public Ic2TradeOMatBlock(final BlockBehaviour.Properties properties) {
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
		if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof Ic2TradeOMatBlockEntity be) {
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
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2TradeOMatBlockEntity be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof Ic2TradeOMatBlockEntity be && !be.isOwner(player)) {
			return 0.0F;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2TradeOMatBlockEntity be) {
			if (!be.isOwner(player)) {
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
		return new Ic2TradeOMatBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.TRADE_O_MAT) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2TradeOMatBlockEntity.serverTick(lvl, p, st, (Ic2TradeOMatBlockEntity) be);
	}

	public static class Ic2TradeOMatBlockEntity extends BaseContainerBlockEntity {
		public static final int SLOT_DEMAND = 0;
		public static final int SLOT_OFFER = 1;
		public static final int SLOT_PAY_IN = 2;
		public static final int SLOT_GOODS_OUT = 3;
		public static final int SLOT_STOCK_START = 4;
		public static final int CONTAINER_SIZE = 22;

		private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		private String ownerUuid = "";
		private int totalTrades = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int index) {
				return index == 0 ? Ic2TradeOMatBlockEntity.this.totalTrades : 0;
			}

			@Override
			public void set(final int index, final int value) {
				if (index == 0) {
					Ic2TradeOMatBlockEntity.this.totalTrades = value;
				}
			}

			@Override
			public int getCount() {
				return 1;
			}
		};

		public Ic2TradeOMatBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.TRADE_O_MAT, pos, state);
		}

		public void setOwner(final Player player) {
			this.ownerUuid = player.getUUID().toString();
			this.setChanged();
		}

		public boolean isOwner(final Player player) {
			return this.ownerUuid.isEmpty() || player.getAbilities().instabuild || this.ownerUuid.equals(player.getUUID().toString());
		}

		public int getTotalTrades() {
			return this.totalTrades;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TradeOMatBlockEntity be) {
			ItemStack demand = be.items.get(SLOT_DEMAND);
			ItemStack offer = be.items.get(SLOT_OFFER);
			ItemStack payIn = be.items.get(SLOT_PAY_IN);
			ItemStack out = be.items.get(SLOT_GOODS_OUT);
			if (demand.isEmpty() || offer.isEmpty() || payIn.isEmpty()) {
				return;
			}
			if (!ItemStack.isSameItemSameComponents(payIn, demand) || payIn.getCount() < demand.getCount()) {
				return;
			}
			if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, offer) || out.getCount() + offer.getCount() > out.getMaxStackSize())) {
				return;
			}
			// Check stock has enough offered items
			int stockSlot = be.findStockSlot(offer);
			if (stockSlot < 0) {
				return;
			}
			// Check stock has space for payment
			if (!be.canStorePayment(demand)) {
				return;
			}

			// Execute atomic trade!
			payIn.shrink(demand.getCount());
			be.items.get(stockSlot).shrink(offer.getCount());
			be.storePayment(demand.copy());
			if (out.isEmpty()) {
				be.items.set(SLOT_GOODS_OUT, offer.copy());
			} else {
				out.grow(offer.getCount());
			}
			be.totalTrades++;
			be.setChanged();
			level.playSound(null, pos, Ic2Sounds.TRADED, SoundSource.BLOCKS, 0.85F, 1.0F);
		}

		private int findStockSlot(final ItemStack needed) {
			for (int i = SLOT_STOCK_START; i < CONTAINER_SIZE; i++) {
				ItemStack st = this.items.get(i);
				if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, needed) && st.getCount() >= needed.getCount()) {
					return i;
				}
			}
			return -1;
		}

		private boolean canStorePayment(final ItemStack pay) {
			for (int i = SLOT_STOCK_START; i < CONTAINER_SIZE; i++) {
				ItemStack st = this.items.get(i);
				if (st.isEmpty() || (ItemStack.isSameItemSameComponents(st, pay) && st.getCount() + pay.getCount() <= st.getMaxStackSize())) {
					return true;
				}
			}
			return false;
		}

		private void storePayment(final ItemStack pay) {
			for (int i = SLOT_STOCK_START; i < CONTAINER_SIZE; i++) {
				ItemStack st = this.items.get(i);
				if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, pay) && st.getCount() + pay.getCount() <= st.getMaxStackSize()) {
					st.grow(pay.getCount());
					return;
				}
			}
			for (int i = SLOT_STOCK_START; i < CONTAINER_SIZE; i++) {
				if (this.items.get(i).isEmpty()) {
					this.items.set(i, pay);
					return;
				}
			}
		}

		@Override
		public int getContainerSize() {
			return CONTAINER_SIZE;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.trade_o_mat");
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
			return new Ic2TradeOMatMenu(containerId, playerInventory, this, this.data, isOwner(playerInventory.player));
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.ownerUuid = input.getStringOr("OwnerUuid", "");
			this.totalTrades = input.getIntOr("TotalTrades", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putString("OwnerUuid", this.ownerUuid);
			output.putInt("TotalTrades", this.totalTrades);
		}
	}
}
