package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.menu.Ic2MassFabricatorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Mass Fabricator (EV input up to 2048 EU/t):
 * - Produces 1 UU-Matter per 1,000,000 EU (or 166,666 EU with Scrap / Scrap Box amplification — 6x boost!).
 * - Pauses when powered by Redstone.
 */
public class Ic2MassFabricatorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, IEuSink, IEuInspectable {
	public static final int SLOT_OUTPUT = 0;
	public static final int SLOT_AMPLIFIER = 1;
	public static final int CONTAINER_SIZE = 2;
	public static final int EU_PER_UU = 1_000_000;

	private static final int[] SLOTS_TOP = {SLOT_AMPLIFIER};
	private static final int[] SLOTS_BOTTOM = {SLOT_OUTPUT};

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int progressEu = 0;
	private int amplifier = 0;
	private int soundTimer = 0;
	private boolean workingThisTick = false;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Math.min(1000, (int) ((Ic2MassFabricatorBlockEntity.this.progressEu * 1000L) / EU_PER_UU));
				case 1 -> Ic2MassFabricatorBlockEntity.this.amplifier & 0xFFFF;
				case 2 -> (Ic2MassFabricatorBlockEntity.this.amplifier >>> 16) & 0xFFFF;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
		}

		@Override
		public int getCount() {
			return 3;
		}
	};

	public Ic2MassFabricatorBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.MASS_FABRICATOR, pos, state);
	}

	public int getProgressEu() {
		return this.progressEu;
	}

	public int getAmplifier() {
		return this.amplifier;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2MassFabricatorBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		boolean dirty = false;

		// Consume Scrap (5,000 amp) or Scrap Box (45,000 amp) into internal amplifier buffer
		if (be.amplifier < 50_000) {
			ItemStack ampStack = be.items.get(SLOT_AMPLIFIER);
			if (ampStack.is(Ic2Items.SCRAP)) {
				ampStack.shrink(1);
				be.amplifier += 5_000;
				dirty = true;
			} else if (ampStack.is(Ic2Items.SCRAP_BOX)) {
				ampStack.shrink(1);
				be.amplifier += 45_000;
				dirty = true;
			}
		}

		// Produce UU-Matter whenever progress reaches 1,000,000 EU
		while (be.progressEu >= EU_PER_UU && be.canAcceptOutput()) {
			be.progressEu -= EU_PER_UU;
			ItemStack out = be.items.get(SLOT_OUTPUT);
			if (out.isEmpty()) {
				be.items.set(SLOT_OUTPUT, new ItemStack(Ic2Items.UU_MATTER, 1));
			} else {
				out.grow(1);
			}
			dirty = true;
		}

		boolean active = be.workingThisTick && !serverLevel.hasNeighborSignal(pos);
		be.workingThisTick = false;
		if (state.getValue(Ic2MassFabricatorBlock.ACTIVE) != active) {
			serverLevel.setBlock(pos, state.setValue(Ic2MassFabricatorBlock.ACTIVE, active), Block.UPDATE_ALL);
		}
		if (active) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.MASSFAB, SoundSource.BLOCKS, 0.4F, 1.0F);
				be.soundTimer = 60;
			} else {
				be.soundTimer--;
			}
		} else {
			be.soundTimer = 0;
		}

		if (dirty) {
			be.setChanged();
		}
	}

	private boolean canAcceptOutput() {
		ItemStack out = this.items.get(SLOT_OUTPUT);
		return out.isEmpty() || (out.is(Ic2Items.UU_MATTER) && out.getCount() < out.getMaxStackSize());
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean acceptsEuFrom(final Direction side) {
		return true;
	}

	@Override
	public int getMaxInputPacket() {
		return EuTier.EV.maxPacket();
	}

	@Override
	public int getDemandedEu() {
		if (this.level != null && this.level.hasNeighborSignal(this.worldPosition)) {
			return 0;
		}
		if (!canAcceptOutput()) {
			return 0;
		}
		return Math.min(EuTier.EV.maxPacket(), Math.max(0, EU_PER_UU - this.progressEu));
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		int demand = getDemandedEu();
		if (demand <= 0 || amount <= 0) {
			return 0;
		}
		int accepted = Math.min(demand, amount);
		int boostedEu = Math.min(accepted, this.amplifier);
		if (boostedEu > 0) {
			this.amplifier -= boostedEu;
			this.progressEu += boostedEu * 6; // Classic IC2 6x Scrap amplification!
		}
		int unboostedEu = accepted - boostedEu;
		if (unboostedEu > 0) {
			this.progressEu += unboostedEu;
		}
		this.workingThisTick = true;
		this.setChanged();
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		int pct = Math.min(100, (int) ((this.progressEu * 100L) / EU_PER_UU));
		return Component.literal(String.format(
			"Mass Fabricator | %d%% (%,d / 1,000,000 EU) | Amplifier: %,d",
			pct,
			this.progressEu,
			this.amplifier
		)).withStyle(ChatFormatting.LIGHT_PURPLE);
	}

	@Override
	public int[] getSlotsForFace(final Direction side) {
		return side == Direction.DOWN ? SLOTS_BOTTOM : SLOTS_TOP;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int index, final ItemStack stack, final @Nullable Direction direction) {
		return index == SLOT_AMPLIFIER && (stack.is(Ic2Items.SCRAP) || stack.is(Ic2Items.SCRAP_BOX));
	}

	@Override
	public boolean canTakeItemThroughFace(final int index, final ItemStack stack, final Direction direction) {
		return index == SLOT_OUTPUT;
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir.mass_fabricator");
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
		return new Ic2MassFabricatorMenu(containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.progressEu = input.getIntOr("ProgressEu", 0);
		this.amplifier = input.getIntOr("Amplifier", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("ProgressEu", this.progressEu);
		output.putInt("Amplifier", this.amplifier);
	}
}
