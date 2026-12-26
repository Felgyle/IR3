package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.menu.Ic2StorageMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Block entity for BatBox, MFE, and MFSU:
 * - Slot 0: Charge item slot (EU -> item)
 * - Slot 1: Discharge item slot (item -> EU)
 * - Accepts EU from 5 faces, emits EU out of the dot face ({@link Ic2StorageBlock#FACING})
 * - Supports classic IC2 redstone behavior modes (0=nothing, 1=emit if full, 2=emit if partially filled,
 *   3=emit if empty, 4=do not output energy, 5=do not output unless full)
 */
public class Ic2StorageBlockEntity extends BaseContainerBlockEntity implements IEuSource, IEuSink, IEuInspectable {
	public static final int SLOT_CHARGE = 0;
	public static final int SLOT_DISCHARGE = 1;
	public static final int CONTAINER_SIZE = 2;
	public static final int REDSTONE_MODES = 6;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int storedEu = 0;
	private int redstoneMode = 0;
	private boolean emittingRedstone = false;
	private java.util.@org.jspecify.annotations.Nullable UUID ownerUuid = null;
	private String ownerName = "";

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2StorageBlockEntity.this.storedEu & 0xFFFF;
				case 1 -> (Ic2StorageBlockEntity.this.storedEu >>> 16) & 0xFFFF;
				case 2 -> Ic2StorageBlockEntity.this.getStorageType().capacity() & 0xFFFF;
				case 3 -> (Ic2StorageBlockEntity.this.getStorageType().capacity() >>> 16) & 0xFFFF;
				case 4 -> Ic2StorageBlockEntity.this.redstoneMode;
				case 5 -> Ic2StorageBlockEntity.this.getStorageType().ordinal();
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			if (index == 4) {
				Ic2StorageBlockEntity.this.redstoneMode = Math.floorMod(value, REDSTONE_MODES);
			}
		}

		@Override
		public int getCount() {
			return 6;
		}
	};

	public Ic2StorageBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.STORAGE, pos, state);
	}

	public StorageType getStorageType() {
		if (this.getBlockState().getBlock() instanceof Ic2StorageBlock block) {
			return block.getStorageType();
		}
		return StorageType.BATBOX;
	}

	public int getStoredEu() {
		return this.storedEu;
	}

	public void setOwner(final java.util.UUID uuid, final String name) {
		this.ownerUuid = uuid;
		this.ownerName = name;
		this.setChanged();
	}

	public String getOwnerName() {
		return this.ownerName.isEmpty() ? "Owner" : this.ownerName;
	}

	public boolean canAccess(final net.minecraft.world.entity.player.Player player) {
		if (this.ownerUuid == null || player.getAbilities().instabuild) {
			return true;
		}
		return this.ownerUuid.equals(player.getUUID());
	}

	public int getRedstoneMode() {
		return this.redstoneMode;
	}

	public void cycleRedstoneMode() {
		this.redstoneMode = (this.redstoneMode + 1) % REDSTONE_MODES;
		this.setChanged();
	}

	public boolean isEmittingRedstone() {
		return this.emittingRedstone;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2StorageBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		StorageType type = be.getStorageType();
		int capacity = type.capacity();
		int packet = type.tier().maxPacket();
		int tierLevel = type.tier().level();
		boolean dirty = false;

		// Discharge slot (item -> storage)
		if (be.storedEu < capacity) {
			ItemStack discharge = be.items.get(SLOT_DISCHARGE);
			if (!discharge.isEmpty() && discharge.getItem() instanceof IElectricItem electric) {
				if (electric instanceof BatteryItem bat && bat.isSingleUse()) {
					int add = Math.min(bat.getMaxEu(discharge), capacity - be.storedEu);
					if (add > 0) {
						be.storedEu += add;
						discharge.shrink(1);
						dirty = true;
					}
				} else {
					int taken = EuItemHelper.discharge(discharge, Math.min(packet, capacity - be.storedEu), tierLevel, false);
					if (taken > 0) {
						be.storedEu += taken;
						dirty = true;
					}
				}
			}
		}

		// Charge slot (storage -> item)
		if (be.storedEu > 0) {
			ItemStack charge = be.items.get(SLOT_CHARGE);
			if (!charge.isEmpty() && charge.getItem() instanceof IElectricItem) {
				int charged = EuItemHelper.charge(charge, Math.min(packet, be.storedEu), tierLevel, false);
				if (charged > 0) {
					be.storedEu -= charged;
					dirty = true;
				}
			}
		}

		// Redstone emission & output gating
		boolean prevRs = be.emittingRedstone;
		boolean poweredBySignal = serverLevel.hasNeighborSignal(pos);
		be.emittingRedstone = switch (be.redstoneMode) {
			case 1 -> be.storedEu >= capacity;
			case 2 -> be.storedEu > 0 && be.storedEu < capacity;
			case 3 -> be.storedEu == 0;
			default -> false;
		};
		if (be.emittingRedstone != prevRs) {
			serverLevel.updateNeighborsAt(pos, state.getBlock());
		}

		boolean allowEmit = switch (be.redstoneMode) {
			case 4 -> !poweredBySignal;
			case 5 -> !poweredBySignal || be.storedEu >= capacity;
			default -> true;
		};

		if (allowEmit && be.storedEu >= packet) {
			int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, packet, be.storedEu);
			if (emitted > 0) {
				be.storedEu -= emitted;
				dirty = true;
			}
		} else if (allowEmit && be.storedEu > 0) {
			int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, packet, be.storedEu);
			if (emitted > 0) {
				be.storedEu -= emitted;
				dirty = true;
			}
		}

		if (dirty) {
			be.setChanged();
		}
	}

	private Direction outputFacing() {
		return this.getBlockState().getValue(Ic2StorageBlock.FACING);
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean emitsEuTo(final Direction side) {
		return side == this.outputFacing();
	}

	@Override
	public int getSourcePacketSize() {
		return this.getStorageType().tier().maxPacket();
	}

	@Override
	public int getAvailableEu() {
		return this.storedEu;
	}

	@Override
	public boolean acceptsEuFrom(final Direction side) {
		return side != this.outputFacing();
	}

	@Override
	public int getMaxInputPacket() {
		return this.getStorageType().tier().maxPacket();
	}

	@Override
	public int getDemandedEu() {
		return Math.max(0, this.getStorageType().capacity() - this.storedEu);
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		if (!this.acceptsEuFrom(fromSide) || amount <= 0) {
			return 0;
		}
		int space = this.getDemandedEu();
		int accepted = Math.min(space, amount);
		if (accepted > 0) {
			this.storedEu += accepted;
			this.setChanged();
		}
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		StorageType type = this.getStorageType();
		return Component.literal(String.format(
			"%s | %,d / %,d EU | Out: %d EU/t (%s)",
			this.getDefaultName().getString(),
			this.storedEu,
			type.capacity(),
			type.tier().maxPacket(),
			type.tier().shortName()
		)).withStyle(type.tier().color());
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir." + this.getStorageType().id());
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
		return new Ic2StorageMenu(containerId, playerInventory, this, this.data, this);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.storedEu = input.getIntOr("StoredEu", 0);
		this.redstoneMode = Math.floorMod(input.getIntOr("RedstoneMode", 0), REDSTONE_MODES);
		String rawOwner = input.getStringOr("OwnerUuid", "");
		this.ownerUuid = rawOwner.isEmpty() ? null : java.util.UUID.fromString(rawOwner);
		this.ownerName = input.getStringOr("OwnerName", "");
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("StoredEu", this.storedEu);
		output.putInt("RedstoneMode", this.redstoneMode);
		if (this.ownerUuid != null) {
			output.putString("OwnerUuid", this.ownerUuid.toString());
			output.putString("OwnerName", this.ownerName);
		}
	}
}
