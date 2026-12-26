package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.item.BatteryItem;
import com.felgyle.ir.ic2.item.UpgradeItem;
import com.felgyle.ir.ic2.menu.Ic2MachineMenu;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Unified block entity for ALL 25 IC2 Classic electric processing machines (Stage 1 + Stage 5):
 * - Single-slot LV machines (Electric Furnace, Macerator, Extractor, Compressor, Recycler, Sawmill,
 *   Electric Blast Furnace, Electric Smoker, Rare Earth Extractor)
 * - Dual-slot Rotary / High-Speed MV machines with spin-up heat/RPM (0..10000 -> up to 10x speed!):
 *   Induction Furnace, Rotary Macerator, Singularity Compressor, Centrifugal Extractor, Compacting Recycler
 * - Dual-input Combiner machines: Alloy Smelter, Canner, Vacuum Canner, Ore Washer, Refinery, Wood Gasificator
 * - Colossal HV 3x3x3 Multiblock machines (4x standalone batch, 16x batch when framed with 26 ir:colossal_base blocks!)
 */
public class Ic2MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, IEuSink, IEuInspectable {
	public static final int SLOT_INPUT_1 = 0;
	public static final int SLOT_INPUT_2 = 1;
	public static final int SLOT_BATTERY = 2;
	public static final int SLOT_OUTPUT_1 = 3;
	public static final int SLOT_OUTPUT_2 = 4;
	public static final int SLOT_UPGRADE_START = 5;
	public static final int UPGRADE_SLOTS = 4;
	public static final int CONTAINER_SIZE = 9;
	public static final int MAX_HEAT = 10000;

	private static final int[] SLOTS_TOP_SINGLE = {SLOT_INPUT_1};
	private static final int[] SLOTS_TOP_DUAL = {SLOT_INPUT_1, SLOT_INPUT_2};
	private static final int[] SLOTS_SIDE = {SLOT_BATTERY};
	private static final int[] SLOTS_BOTTOM_SINGLE = {SLOT_OUTPUT_1};
	private static final int[] SLOTS_BOTTOM_DUAL = {SLOT_OUTPUT_1, SLOT_OUTPUT_2};

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int storedEu = 0;
	private int progress = 0;
	private int heat = 0; // Induction heat / Rotary RPM / Colossal formed indicator (10000 when formed)
	private int soundTimer = 0;
	private int ejectCooldown = 0;
	private boolean colossalFormed = false;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2MachineBlockEntity.this.storedEu & 0xFFFF;
				case 1 -> (Ic2MachineBlockEntity.this.storedEu >>> 16) & 0xFFFF;
				case 2 -> Ic2MachineBlockEntity.this.getMaxEnergy() & 0xFFFF;
				case 3 -> (Ic2MachineBlockEntity.this.getMaxEnergy() >>> 16) & 0xFFFF;
				case 4 -> Ic2MachineBlockEntity.this.progress;
				case 5 -> Ic2MachineBlockEntity.this.getEffectiveProcessTicks();
				case 6 -> Ic2MachineBlockEntity.this.getMachineType().isColossal()
					? (Ic2MachineBlockEntity.this.colossalFormed ? 10000 : 2500)
					: Ic2MachineBlockEntity.this.heat;
				case 7 -> Ic2MachineBlockEntity.this.getMachineType().ordinal();
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 4 -> Ic2MachineBlockEntity.this.progress = value;
				case 6 -> Ic2MachineBlockEntity.this.heat = value;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return 8;
		}
	};

	public Ic2MachineBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.MACHINE, pos, state);
	}

	public Ic2MachineType getMachineType() {
		if (this.getBlockState().getBlock() instanceof Ic2MachineBlock block) {
			return block.getMachineType();
		}
		return Ic2MachineType.MACERATOR;
	}

	public int getStoredEu() {
		return this.storedEu;
	}

	public int getHeat() {
		return this.heat;
	}

	public boolean isColossalFormed() {
		return this.colossalFormed;
	}

	public int countUpgrade(final UpgradeItem.Type upgradeType) {
		int total = 0;
		int maxSlots = this.getMachineType().isDualSlots() ? 2 : UPGRADE_SLOTS;
		for (int i = 0; i < maxSlots; i++) {
			ItemStack stack = this.items.get(SLOT_UPGRADE_START + i);
			if (!stack.isEmpty() && stack.getItem() instanceof UpgradeItem upgrade && upgrade.getUpgradeType() == upgradeType) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public EuTier getEffectiveTier() {
		return this.getMachineType().baseTier().upgraded(this.countUpgrade(UpgradeItem.Type.TRANSFORMER));
	}

	public int getMaxEnergy() {
		int storageUpgrades = this.countUpgrade(UpgradeItem.Type.ENERGY_STORAGE);
		return this.getMachineType().baseCapacity() + storageUpgrades * 10_000;
	}

	public int getEffectiveEuPerTick() {
		int overclockers = Math.min(12, this.countUpgrade(UpgradeItem.Type.OVERCLOCKER));
		double mult = Math.pow(1.6D, overclockers);
		return Math.max(1, (int) Math.round(this.getMachineType().baseEuPerTick() * mult));
	}

	public int getEffectiveProcessTicks() {
		Ic2MachineType type = this.getMachineType();
		int overclockers = Math.min(12, this.countUpgrade(UpgradeItem.Type.OVERCLOCKER));
		double ticks = type.baseProcessTicks() * Math.pow(0.7D, overclockers);
		if (type.usesHeatSpeedup()) {
			double heatSpeed = 1.0D + 9.0D * ((double) this.heat / (double) MAX_HEAT);
			ticks /= heatSpeed;
		}
		return Math.max(1, (int) Math.round(ticks));
	}

	/**
	 * Checks whether a 3x3x3 cube of {@code ir:colossal_base} surrounds/backs this Colossal controller (26 frame blocks).
	 */
	public static boolean checkColossalStructure(final Level level, final BlockPos controllerPos, final Direction front) {
		Direction back = front.getOpposite();
		Direction right = front.getClockWise();
		int baseCount = 0;
		for (int depth = 0; depth <= 2; depth++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dr = -1; dr <= 1; dr++) {
					if (depth == 0 && dy == 0 && dr == 0) {
						continue;
					}
					BlockPos check = controllerPos.relative(back, depth).relative(right, dr).above(dy);
					if (level.getBlockState(check).is(Ic2Blocks.COLOSSAL_BASE)) {
						baseCount++;
					}
				}
			}
		}
		return baseCount >= 26;
	}

	private static ItemStack resolveSingleOutput(final ServerLevel level, final Ic2MachineType type, final ItemStack input) {
		if (input.isEmpty()) {
			return ItemStack.EMPTY;
		}
		if (type == Ic2MachineType.ELECTRIC_SMOKER) {
			if (!input.has(DataComponents.FOOD)) {
				return ItemStack.EMPTY;
			}
			return Ic2IronFurnaceBlockEntity.resolveSmeltResult(level, input);
		}
		if (type == Ic2MachineType.ELECTRIC_BLAST_FURNACE) {
			if (input.has(DataComponents.FOOD)) {
				return ItemStack.EMPTY;
			}
			return Ic2IronFurnaceBlockEntity.resolveSmeltResult(level, input);
		}
		if (type.isFurnaceLike()) {
			return Ic2IronFurnaceBlockEntity.resolveSmeltResult(level, input);
		}
		if (type.isRecyclerLike()) {
			return new ItemStack(Ic2Items.SCRAP);
		}
		Ic2Recipes.MachineRecipe recipe = Ic2Recipes.find(type, input);
		return recipe != null ? recipe.createOutputStack() : ItemStack.EMPTY;
	}

	private static int resolveSingleConsumeCount(final Ic2MachineType type, final ItemStack input) {
		if (type.isFurnaceLike() || type.isRecyclerLike()) {
			return 1;
		}
		Ic2Recipes.MachineRecipe recipe = Ic2Recipes.find(type, input);
		return recipe != null ? recipe.inputCount() : 1;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2MachineBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		Ic2MachineType type = be.getMachineType();
		int maxEnergy = be.getMaxEnergy();
		if (be.storedEu > maxEnergy) {
			be.storedEu = maxEnergy;
		}
		boolean dirty = false;

		if (type.isColossal() && (serverLevel.getGameTime() % 20 == 0 || !be.colossalFormed)) {
			be.colossalFormed = checkColossalStructure(serverLevel, pos, state.getValue(Ic2MachineBlock.FACING));
		}

		// Discharge battery slot into internal buffer
		if (be.storedEu < maxEnergy) {
			ItemStack batStack = be.items.get(SLOT_BATTERY);
			if (!batStack.isEmpty() && batStack.getItem() instanceof IElectricItem electric) {
				if (electric instanceof BatteryItem bat && bat.isSingleUse()) {
					int add = Math.min(bat.getMaxEu(batStack), maxEnergy - be.storedEu);
					if (add > 0) {
						be.storedEu += add;
						batStack.shrink(1);
						dirty = true;
					}
				} else {
					int maxPull = Math.min(be.getEffectiveTier().maxPacket(), maxEnergy - be.storedEu);
					int pulled = EuItemHelper.discharge(batStack, maxPull, be.getEffectiveTier().level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
		}

		boolean working = false;
		int euCost = be.getEffectiveEuPerTick();
		int neededTicks = be.getEffectiveProcessTicks();

		if (type.isDualRecipeCombiner()) {
			// Dual-input combiner machines (Alloy Smelter, Canner, Vacuum Canner, Ore Washer, Refinery, Wood Gasificator)
			Ic2Recipes.DualMatch match = Ic2Recipes.findDual(type, be.items.get(SLOT_INPUT_1), be.items.get(SLOT_INPUT_2));
			ItemStack out1 = match != null ? match.recipe().createOutput1() : ItemStack.EMPTY;
			ItemStack out2 = match != null ? match.recipe().createOutput2() : ItemStack.EMPTY;
			boolean canProcess = match != null
				&& canInsert(be.items.get(SLOT_OUTPUT_1), out1)
				&& (out2.isEmpty() || canInsert(be.items.get(SLOT_OUTPUT_2), out2));

			if (canProcess && be.storedEu >= euCost) {
				be.storedEu -= euCost;
				working = true;
				be.progress++;
				if (be.progress >= neededTicks) {
					be.progress = 0;
					if (match.swapped()) {
						be.items.get(SLOT_INPUT_2).shrink(match.recipe().countA());
						be.items.get(SLOT_INPUT_1).shrink(match.recipe().countB());
					} else {
						be.items.get(SLOT_INPUT_1).shrink(match.recipe().countA());
						be.items.get(SLOT_INPUT_2).shrink(match.recipe().countB());
					}
					insertOutput(be.items, SLOT_OUTPUT_1, out1);
					if (!out2.isEmpty()) {
						insertOutput(be.items, SLOT_OUTPUT_2, out2);
					}
				}
				dirty = true;
			} else if (!canProcess && be.progress > 0) {
				be.progress = 0;
				dirty = true;
			}
		} else if (type.isDualSlots()) {
			// Dual parallel slots: Induction Furnace, Rotary/Singularity/Centrifugal/Compacting MV machines, & Colossal HV machines!
			ItemStack in1 = be.items.get(SLOT_INPUT_1);
			ItemStack in2 = be.items.get(SLOT_INPUT_2);
			ItemStack res1 = resolveSingleOutput(serverLevel, type, in1);
			ItemStack res2 = resolveSingleOutput(serverLevel, type, in2);
			boolean can1 = !res1.isEmpty() && canInsert(be.items.get(SLOT_OUTPUT_1), res1);
			boolean can2 = !res2.isEmpty() && canInsert(be.items.get(SLOT_OUTPUT_2), res2);
			boolean hasWork = can1 || can2;
			boolean keepWarm = type.usesHeatSpeedup() && serverLevel.hasNeighborSignal(pos);

			if (hasWork && be.storedEu >= euCost) {
				be.storedEu -= euCost;
				working = true;
				if (type.usesHeatSpeedup()) {
					be.heat = Math.min(MAX_HEAT, be.heat + 6);
				}
				be.progress++;
				if (be.progress >= neededTicks) {
					be.progress = 0;
					int batchLimit = type.isColossal() ? (be.colossalFormed ? 16 : 4) : 1;
					if (can1) {
						processParallelBatch(serverLevel, type, be.items, SLOT_INPUT_1, SLOT_OUTPUT_1, batchLimit);
					}
					if (can2) {
						processParallelBatch(serverLevel, type, be.items, SLOT_INPUT_2, SLOT_OUTPUT_2, batchLimit);
					}
				}
				dirty = true;
			} else {
				if (be.progress > 0) {
					be.progress = 0;
					dirty = true;
				}
				if (keepWarm && be.storedEu >= 1) {
					be.storedEu -= 1;
					be.heat = Math.min(MAX_HEAT, be.heat + 3);
					working = true;
					dirty = true;
				} else if (type.usesHeatSpeedup() && be.heat > 0) {
					be.heat = Math.max(0, be.heat - 2);
					dirty = true;
				}
			}
		} else {
			// Standard 1-input / 1-output electric machines
			ItemStack input = be.items.get(SLOT_INPUT_1);
			ItemStack output = resolveSingleOutput(serverLevel, type, input);
			int consumeCount = resolveSingleConsumeCount(type, input);
			boolean isRecycler = type.isRecyclerLike();

			boolean canProcess = !output.isEmpty() && canInsert(be.items.get(SLOT_OUTPUT_1), output);
			if (canProcess && be.storedEu >= euCost) {
				be.storedEu -= euCost;
				working = true;
				be.progress++;
				if (be.progress >= neededTicks) {
					be.progress = 0;
					input.shrink(consumeCount);
					if (isRecycler) {
						if (serverLevel.getRandom().nextInt(8) == 0) {
							insertOutput(be.items, SLOT_OUTPUT_1, output);
						}
					} else {
						insertOutput(be.items, SLOT_OUTPUT_1, output);
					}
				}
				dirty = true;
			} else if (!canProcess && be.progress > 0) {
				be.progress = 0;
				dirty = true;
			}
		}

		// Ejector Upgrade: push finished outputs into adjacent inventories
		if (be.countUpgrade(UpgradeItem.Type.EJECTOR) > 0) {
			if (be.ejectCooldown <= 0) {
				if (be.tryEjectOutputs(serverLevel, pos)) {
					dirty = true;
				}
				be.ejectCooldown = 10;
			} else {
				be.ejectCooldown--;
			}
		}

		if (state.getValue(Ic2MachineBlock.ACTIVE) != working) {
			serverLevel.setBlock(pos, state.setValue(Ic2MachineBlock.ACTIVE, working), Block.UPDATE_ALL);
		}
		if (working) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, type.sound(), SoundSource.BLOCKS, 0.35F, 1.0F);
				be.soundTimer = 45;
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

	private static void processParallelBatch(
		final ServerLevel level,
		final Ic2MachineType type,
		final NonNullList<ItemStack> items,
		final int inSlot,
		final int outSlot,
		final int batchLimit
	) {
		for (int b = 0; b < batchLimit; b++) {
			ItemStack in = items.get(inSlot);
			if (in.isEmpty()) {
				break;
			}
			ItemStack res = resolveSingleOutput(level, type, in);
			int consume = resolveSingleConsumeCount(type, in);
			if (res.isEmpty() || in.getCount() < consume || !canInsert(items.get(outSlot), res)) {
				break;
			}
			in.shrink(consume);
			if (type.isRecyclerLike()) {
				int denom = type == Ic2MachineType.COMPACTING_RECYCLER || type == Ic2MachineType.COLOSSAL_RECYCLER ? 6 : 8;
				if (level.getRandom().nextInt(denom) == 0) {
					insertOutput(items, outSlot, res);
				}
			} else {
				insertOutput(items, outSlot, res);
			}
		}
	}

	private boolean tryEjectOutputs(final ServerLevel level, final BlockPos pos) {
		boolean movedAny = false;
		int[] outSlots = this.getMachineType().isDualSlots() ? SLOTS_BOTTOM_DUAL : SLOTS_BOTTOM_SINGLE;
		for (int slotIdx : outSlots) {
			ItemStack stack = this.items.get(slotIdx);
			if (stack.isEmpty()) {
				continue;
			}
			for (Direction dir : Direction.values()) {
				BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
				if (!(neighbor instanceof Container target) || neighbor == this) {
					continue;
				}
				if (insertIntoContainer(target, stack)) {
					movedAny = true;
					if (stack.isEmpty()) {
						this.items.set(slotIdx, ItemStack.EMPTY);
						break;
					}
				}
			}
		}
		return movedAny;
	}

	public static boolean insertIntoContainer(final Container target, final ItemStack source) {
		boolean changed = false;
		for (int i = 0; i < target.getContainerSize() && !source.isEmpty(); i++) {
			ItemStack existing = target.getItem(i);
			if (existing.isEmpty()) {
				target.setItem(i, source.copy());
				source.setCount(0);
				target.setChanged();
				return true;
			}
			if (ItemStack.isSameItemSameComponents(existing, source) && existing.getCount() < existing.getMaxStackSize()) {
				int add = Math.min(source.getCount(), existing.getMaxStackSize() - existing.getCount());
				existing.grow(add);
				source.shrink(add);
				target.setChanged();
				changed = true;
			}
		}
		return changed;
	}

	private static boolean canInsert(final ItemStack existing, final ItemStack result) {
		if (existing.isEmpty()) {
			return true;
		}
		return ItemStack.isSameItemSameComponents(existing, result)
			&& existing.getCount() + result.getCount() <= existing.getMaxStackSize();
	}

	private static void insertOutput(final NonNullList<ItemStack> items, final int slot, final ItemStack result) {
		ItemStack existing = items.get(slot);
		if (existing.isEmpty()) {
			items.set(slot, result.copy());
		} else {
			existing.grow(result.getCount());
		}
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
		return this.getEffectiveTier().maxPacket();
	}

	@Override
	public int getDemandedEu() {
		return Math.max(0, this.getMaxEnergy() - this.storedEu);
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		if (amount <= 0) {
			return 0;
		}
		int accepted = Math.min(this.getDemandedEu(), amount);
		if (accepted > 0) {
			this.storedEu += accepted;
			this.setChanged();
		}
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		EuTier tier = this.getEffectiveTier();
		Ic2MachineType type = this.getMachineType();
		if (type.isColossal()) {
			return Component.literal(String.format(
				"%s | %,d / %,d EU | 3x3: %s (%dx) | Max In: %d EU/t (%s)",
				this.getDefaultName().getString(),
				this.storedEu,
				this.getMaxEnergy(),
				this.colossalFormed ? "FORMED" : "Standalone",
				this.colossalFormed ? 16 : 4,
				tier.maxPacket(),
				tier.shortName()
			)).withStyle(tier.color());
		}
		if (type.usesHeatSpeedup()) {
			return Component.literal(String.format(
				"%s | %,d / %,d EU | Speed/Heat: %d%% | Max In: %d EU/t (%s)",
				this.getDefaultName().getString(),
				this.storedEu,
				this.getMaxEnergy(),
				this.heat / 100,
				tier.maxPacket(),
				tier.shortName()
			)).withStyle(tier.color());
		}
		return Component.literal(String.format(
			"%s | %,d / %,d EU | Use: %d EU/t | Max In: %d EU/t (%s)",
			this.getDefaultName().getString(),
			this.storedEu,
			this.getMaxEnergy(),
			this.getEffectiveEuPerTick(),
			tier.maxPacket(),
			tier.shortName()
		)).withStyle(tier.color());
	}

	@Override
	public int[] getSlotsForFace(final Direction side) {
		boolean dual = this.getMachineType().isDualSlots();
		if (side == Direction.UP) {
			return dual ? SLOTS_TOP_DUAL : SLOTS_TOP_SINGLE;
		}
		if (side == Direction.DOWN) {
			return dual ? SLOTS_BOTTOM_DUAL : SLOTS_BOTTOM_SINGLE;
		}
		return SLOTS_SIDE;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int index, final ItemStack stack, final @Nullable Direction direction) {
		return index == SLOT_INPUT_1
			|| (index == SLOT_INPUT_2 && this.getMachineType().isDualSlots())
			|| (index == SLOT_BATTERY && stack.getItem() instanceof IElectricItem);
	}

	@Override
	public boolean canTakeItemThroughFace(final int index, final ItemStack stack, final Direction direction) {
		return index == SLOT_OUTPUT_1 || index == SLOT_OUTPUT_2;
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir." + this.getMachineType().id());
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
		return Ic2MachineMenu.forServer(this.getMachineType(), containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.storedEu = input.getIntOr("StoredEu", 0);
		this.progress = input.getIntOr("Progress", 0);
		this.heat = input.getIntOr("Heat", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("StoredEu", this.storedEu);
		output.putInt("Progress", this.progress);
		output.putInt("Heat", this.heat);
	}
}
