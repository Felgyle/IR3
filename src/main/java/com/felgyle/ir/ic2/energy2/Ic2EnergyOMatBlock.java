package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Energy-O-Mat: coin-operated EU vending machine! Insert Industrial Credits -> unlocks 10,000 EU per credit
 * emitted cleanly out the front face!
 */
public class Ic2EnergyOMatBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2EnergyOMatBlock(final BlockBehaviour.Properties properties) {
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
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.ENERGY_O_MAT ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Be be) {
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BaseContainerBlockEntity implements IEuSink, IEuSource, IEuInspectable {
		public static final int SLOT_PAY_IN = 0;
		public static final int SLOT_PAY_STORE = 1;
		public static final int MAX_EU = 200_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
		private int storedEu = 0;
		private int paidAllowance = 0;
		private int priceCredits = 1;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 6 -> Be.this.priceCredits;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
				if (i == 6) Be.this.priceCredits = Math.max(1, v);
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.ENERGY_O_MAT, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			ItemStack pay = be.items.get(SLOT_PAY_IN);
			ItemStack store = be.items.get(SLOT_PAY_STORE);
			if (pay.is(Ic2Items.INDUSTRIAL_COIN) && pay.getCount() >= be.priceCredits && be.paidAllowance <= 0) {
				if (store.isEmpty() || (store.is(Ic2Items.INDUSTRIAL_COIN) && store.getCount() + be.priceCredits <= store.getMaxStackSize())) {
					pay.shrink(be.priceCredits);
					if (store.isEmpty()) be.items.set(SLOT_PAY_STORE, new ItemStack(Ic2Items.INDUSTRIAL_COIN, be.priceCredits));
					else store.grow(be.priceCredits);
					be.paidAllowance += 10_000;
					serverLevel.playSound(null, pos, Ic2Sounds.TRADED, SoundSource.BLOCKS, 0.7F, 1.0F);
					dirty = true;
				}
			}
			if (be.paidAllowance > 0 && be.storedEu > 0) {
				int toSend = Math.min(Math.min(be.paidAllowance, be.storedEu), EuTier.MV.maxPacket());
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, EuTier.MV.maxPacket(), toSend);
				if (emitted > 0) {
					be.storedEu -= emitted;
					be.paidAllowance -= emitted;
					dirty = true;
				}
			}
			if (dirty) {
				be.setChanged();
			}
		}

		private Direction outFace() {
			return this.getBlockState().getValue(FACING);
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return side != this.outFace();
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return side == this.outFace();
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.MV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, MAX_EU - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			if (!this.acceptsEuFrom(fromSide)) return 0;
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public int getSourcePacketSize() {
			return EuTier.MV.maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return Math.min(this.storedEu, this.paidAllowance);
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Energy-O-Mat | Price: %d Cr / 10k EU | Allowance: %,d EU | Buffer: %,d EU",
				this.priceCredits, this.paidAllowance, this.storedEu
			)).withStyle(EuTier.MV.color());
		}

		@Override
		public int getContainerSize() {
			return 3;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.energy_o_mat");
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
		protected AbstractContainerMenu createMenu(final int id, final Inventory inv) {
			return new Ic2GenericMachineMenu(Ic2Menus.ENERGY_O_MAT, Ic2PanelLayout.ENERGY_O_MAT, id, inv, this, this.data, (player, btn) -> {
				this.priceCredits = (this.priceCredits % 8) + 1;
				this.setChanged();
			});
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(3, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.paidAllowance = input.getIntOr("PaidAllowance", 0);
			this.priceCredits = Math.max(1, input.getIntOr("Price", 1));
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("PaidAllowance", this.paidAllowance);
			output.putInt("Price", this.priceCredits);
		}
	}
}
