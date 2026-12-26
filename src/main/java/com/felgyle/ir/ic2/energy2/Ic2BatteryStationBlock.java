package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Tiered Battery Station (LV / MV / HV / EV): discharges up to 15 batteries/crystals straight into the EU EnergyNet!
 */
public class Ic2BatteryStationBlock extends Block implements EntityBlock, IWrenchable {
	private final EuTier tier;
	private final int capacity;

	public Ic2BatteryStationBlock(final EuTier tier, final int capacity, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tier = tier;
		this.capacity = capacity;
	}

	public EuTier getTier() {
		return this.tier;
	}

	public int getCapacity() {
		return this.capacity;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.BATTERY_STATION ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends BaseContainerBlockEntity implements IEuSource, IEuInspectable {
		private NonNullList<ItemStack> items = NonNullList.withSize(15, ItemStack.EMPTY);
		private int storedEu = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				int cap = Be.this.getCapacity();
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> cap & 0xFFFF;
					case 3 -> (cap >>> 16) & 0xFFFF;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.BATTERY_STATION, pos, state);
		}

		private EuTier getTier() {
			return this.getBlockState().getBlock() instanceof Ic2BatteryStationBlock b ? b.getTier() : EuTier.LV;
		}

		private int getCapacity() {
			return this.getBlockState().getBlock() instanceof Ic2BatteryStationBlock b ? b.getCapacity() : 40_000;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			EuTier t = be.getTier();
			int cap = be.getCapacity();
			boolean dirty = false;
			int space = cap - be.storedEu;
			if (space > 0) {
				int pullBudget = Math.min(space, t.maxPacket() * 2);
				for (int i = 0; i < 15 && pullBudget > 0; i++) {
					ItemStack st = be.items.get(i);
					if (!st.isEmpty() && st.getItem() instanceof IElectricItem) {
						int pulled = EuItemHelper.discharge(st, pullBudget, t.level(), false);
						if (pulled > 0) {
							be.storedEu += pulled;
							pullBudget -= pulled;
							dirty = true;
						}
					}
				}
			}
			if (be.storedEu > 0) {
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, t.maxPacket(), be.storedEu);
				if (emitted > 0) {
					be.storedEu -= emitted;
					dirty = true;
				}
			}
			if (dirty) {
				be.setChanged();
			}
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return true;
		}

		@Override
		public int getSourcePacketSize() {
			return this.getTier().maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.storedEu;
		}

		@Override
		public Component getEuReaderReport() {
			EuTier t = this.getTier();
			return Component.literal(String.format(
				"%s Battery Station | %,d / %,d EU | Out: %d EU/t",
				t.shortName(), this.storedEu, this.getCapacity(), t.maxPacket()
			)).withStyle(t.color());
		}

		@Override
		public int getContainerSize() {
			return 15;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable(this.getBlockState().getBlock().getDescriptionId());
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
			return new Ic2GenericMachineMenu(Ic2Menus.BATTERY_STATION, Ic2PanelLayout.BATTERY_STATION, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(15, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
		}
	}
}
