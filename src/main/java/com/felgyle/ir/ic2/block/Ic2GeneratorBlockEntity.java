package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.menu.Ic2GeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Unified block entity for all Stage 1 IC2 Classic EU Generators:
 * - Slot 0: Charge slot (charges batteries/crystals/electric tools)
 * - Slot 1: Fuel / Lava / Water input slot
 * - Slot 2: Empty container output slot (Geothermal / Water Mill)
 */
public class Ic2GeneratorBlockEntity extends BaseContainerBlockEntity implements IEuSource, IEuInspectable {
	public static final int SLOT_CHARGE = 0;
	public static final int SLOT_FUEL = 1;
	public static final int SLOT_OUTPUT = 2;
	public static final int CONTAINER_SIZE = 3;
	public static final int MAX_LAVA_MB = 24000;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int storedEu = 0;
	private int fuelBurnTicks = 0;
	private int maxFuelBurnTicks = 0;
	private int lavaMb = 0;
	private int currentProduction = 0;
	private int soundTimer = 0;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2GeneratorBlockEntity.this.storedEu;
				case 1 -> Ic2GeneratorBlockEntity.this.getGeneratorType().maxStorage();
				case 2 -> Ic2GeneratorBlockEntity.this.fuelBurnTicks;
				case 3 -> Ic2GeneratorBlockEntity.this.maxFuelBurnTicks;
				case 4 -> Ic2GeneratorBlockEntity.this.lavaMb;
				case 5 -> Ic2GeneratorBlockEntity.this.currentProduction;
				case 6 -> Ic2GeneratorBlockEntity.this.getGeneratorType().ordinal();
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> Ic2GeneratorBlockEntity.this.storedEu = value;
				case 2 -> Ic2GeneratorBlockEntity.this.fuelBurnTicks = value;
				case 3 -> Ic2GeneratorBlockEntity.this.maxFuelBurnTicks = value;
				case 4 -> Ic2GeneratorBlockEntity.this.lavaMb = value;
				case 5 -> Ic2GeneratorBlockEntity.this.currentProduction = value;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return 7;
		}
	};

	public Ic2GeneratorBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.GENERATOR, pos, state);
	}

	public GeneratorType getGeneratorType() {
		if (this.getBlockState().getBlock() instanceof Ic2GeneratorBlock block) {
			return block.getGeneratorType();
		}
		return GeneratorType.GENERATOR;
	}

	public int getStoredEu() {
		return this.storedEu;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2GeneratorBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		GeneratorType type = be.getGeneratorType();
		int maxStorage = type.maxStorage();
		int produced = 0;
		boolean dirty = false;

		switch (type) {
			case GENERATOR, SLAG_GENERATOR -> {
				if (be.fuelBurnTicks <= 0 && be.storedEu < maxStorage) {
					ItemStack fuel = be.items.get(SLOT_FUEL);
					if (!fuel.isEmpty()) {
						int burn = ResolvableInt.getFromItem(
							fuel,
							DataComponents.COOKING_FUEL,
							CookingFuel::burnTime,
							be.getLootContext(serverLevel),
							0
						);
						if (burn > 0) {
							int genTicks = Math.max(1, burn / 4);
							be.fuelBurnTicks = genTicks;
							be.maxFuelBurnTicks = genTicks;
							ItemStackTemplate remainder = fuel.getCraftingRemainder();
							fuel.shrink(1);
							if (fuel.isEmpty() && remainder != null) {
								be.items.set(SLOT_FUEL, remainder.create());
							}
							if (type == GeneratorType.SLAG_GENERATOR && serverLevel.getRandom().nextInt(3) == 0) {
								ItemStack out = be.items.get(SLOT_OUTPUT);
								if (out.isEmpty()) {
									be.items.set(SLOT_OUTPUT, new ItemStack(Ic2Items.SCRAP));
								} else if (out.is(Ic2Items.SCRAP) && out.getCount() < out.getMaxStackSize()) {
									out.grow(1);
								}
							}
							dirty = true;
						}
					}
				}
				if (be.fuelBurnTicks > 0 && be.storedEu < maxStorage) {
					be.fuelBurnTicks--;
					produced = Math.min(type.nominalProduction(), maxStorage - be.storedEu);
					be.storedEu += produced;
					dirty = true;
				}
			}
			case GEOTHERMAL, THERMAL_GENERATOR -> {
				ItemStack fuel = be.items.get(SLOT_FUEL);
				if (!fuel.isEmpty() && be.lavaMb + 1000 <= MAX_LAVA_MB) {
					ItemStack out = be.items.get(SLOT_OUTPUT);
					if (fuel.is(Items.LAVA_BUCKET) && (out.isEmpty() || (out.is(Items.BUCKET) && out.getCount() < out.getMaxStackSize()))) {
						fuel.shrink(1);
						if (out.isEmpty()) {
							be.items.set(SLOT_OUTPUT, new ItemStack(Items.BUCKET));
						} else {
							out.grow(1);
						}
						be.lavaMb += 1000;
						dirty = true;
					} else if (fuel.is(Ic2Items.LAVA_CELL) && (out.isEmpty() || (out.is(Ic2Items.EMPTY_CELL) && out.getCount() < out.getMaxStackSize()))) {
						fuel.shrink(1);
						if (out.isEmpty()) {
							be.items.set(SLOT_OUTPUT, new ItemStack(Ic2Items.EMPTY_CELL));
						} else {
							out.grow(1);
						}
						be.lavaMb += 1000;
						dirty = true;
					}
				}
				if (be.lavaMb > 0 && be.storedEu < maxStorage) {
					be.lavaMb--;
					produced = Math.min(type.nominalProduction(), maxStorage - be.storedEu);
					be.storedEu += produced;
					dirty = true;
				}
			}
			case LIQUID_FUEL_GENERATOR -> {
				ItemStack fuel = be.items.get(SLOT_FUEL);
				if (!fuel.isEmpty() && be.lavaMb + 1000 <= MAX_LAVA_MB) {
					int fuelVal = 0;
					if (fuel.is(Ic2Items.FUEL_CELL)) fuelVal = 2000;
					else if (fuel.is(Ic2Items.BIO_FUEL_CELL)) fuelVal = 1500;
					else if (fuel.is(Ic2Items.COALFUEL_CELL)) fuelVal = 1200;
					else if (fuel.is(Ic2Items.WOODGAS_CELL)) fuelVal = 800;
					if (fuelVal > 0) {
						ItemStack out = be.items.get(SLOT_OUTPUT);
						if (out.isEmpty() || (out.is(Ic2Items.EMPTY_CELL) && out.getCount() < out.getMaxStackSize())) {
							fuel.shrink(1);
							if (out.isEmpty()) {
								be.items.set(SLOT_OUTPUT, new ItemStack(Ic2Items.EMPTY_CELL));
							} else {
								out.grow(1);
							}
							be.lavaMb = Math.min(MAX_LAVA_MB, be.lavaMb + fuelVal);
							dirty = true;
						}
					}
				}
				if (be.lavaMb > 0 && be.storedEu < maxStorage) {
					be.lavaMb--;
					produced = Math.min(type.nominalProduction(), maxStorage - be.storedEu);
					be.storedEu += produced;
					dirty = true;
				}
			}
			case SOLAR, LV_SOLAR, MV_SOLAR, HV_SOLAR -> {
				boolean sunVisible = serverLevel.dimensionType().hasSkyLight()
					&& !serverLevel.isDarkOutside()
					&& !serverLevel.isRaining()
					&& serverLevel.canSeeSky(pos.above());
				if (sunVisible) {
					produced = Math.min(type.nominalProduction(), maxStorage - be.storedEu);
					if (produced > 0) {
						be.storedEu += produced;
						dirty = true;
					}
					if (produced == 0) {
						produced = type.nominalProduction();
					}
				}
			}
			case WATER_MILL, LV_WATER_MILL, MV_WATER_MILL, HV_WATER_MILL, OCEAN_GENERATOR, WAVE_GENERATOR -> {
				if (be.fuelBurnTicks <= 0 && be.storedEu < maxStorage) {
					ItemStack fuel = be.items.get(SLOT_FUEL);
					ItemStack out = be.items.get(SLOT_OUTPUT);
					if (fuel.is(Items.WATER_BUCKET) && (out.isEmpty() || (out.is(Items.BUCKET) && out.getCount() < out.getMaxStackSize()))) {
						fuel.shrink(1);
						if (out.isEmpty()) {
							be.items.set(SLOT_OUTPUT, new ItemStack(Items.BUCKET));
						} else {
							out.grow(1);
						}
						be.fuelBurnTicks = 500;
						be.maxFuelBurnTicks = 500;
						dirty = true;
					} else if (fuel.is(Ic2Items.WATER_CELL) && (out.isEmpty() || (out.is(Ic2Items.EMPTY_CELL) && out.getCount() < out.getMaxStackSize()))) {
						fuel.shrink(1);
						if (out.isEmpty()) {
							be.items.set(SLOT_OUTPUT, new ItemStack(Ic2Items.EMPTY_CELL));
						} else {
							out.grow(1);
						}
						be.fuelBurnTicks = 500;
						be.maxFuelBurnTicks = 500;
						dirty = true;
					}
				}
				if (be.fuelBurnTicks > 0 && be.storedEu < maxStorage) {
					be.fuelBurnTicks--;
					produced = Math.min(type.nominalProduction(), maxStorage - be.storedEu);
					be.storedEu += produced;
					dirty = true;
				} else if (be.storedEu < maxStorage) {
					int waterCount = 0;
					for (int dx = -1; dx <= 1; dx++) {
						for (int dy = -1; dy <= 1; dy++) {
							for (int dz = -1; dz <= 1; dz++) {
								if (dx == 0 && dy == 0 && dz == 0) {
									continue;
								}
								if (serverLevel.getFluidState(pos.offset(dx, dy, dz)).is(Fluids.WATER)) {
									waterCount++;
								}
							}
						}
					}
					if (waterCount > 0) {
						double ratio = waterCount / 16.0D;
						if (type == GeneratorType.WAVE_GENERATOR) {
							ratio *= (0.65D + 0.35D * Math.sin(serverLevel.getGameTime() * 0.1D));
						}
						int eu = Math.max(1, (int) Math.round(type.nominalProduction() * Math.min(1.0D, ratio)));
						if (type == GeneratorType.WATER_MILL && serverLevel.getGameTime() % 4 != 0) {
							eu = 0;
						}
						if (eu > 0) {
							produced = Math.min(eu, maxStorage - be.storedEu);
							be.storedEu += produced;
							dirty = true;
						}
					}
				}
			}
			case WIND_MILL, WIND_TURBINE -> {
				if (be.storedEu < maxStorage && pos.getY() > 64) {
					int obstructions = 0;
					for (int dx = -2; dx <= 2; dx++) {
						for (int dz = -2; dz <= 2; dz++) {
							if ((dx != 0 || dz != 0) && !serverLevel.isEmptyBlock(pos.offset(dx, 0, dz))) {
								obstructions++;
							}
						}
					}
					double heightFactor = Math.min(2.5D, (pos.getY() - 64) / 48.0D);
					double weatherMult = serverLevel.isThundering() ? 1.5D : (serverLevel.isRaining() ? 1.2D : 1.0D);
					double scale = type == GeneratorType.WIND_TURBINE ? 24.0D : 3.0D;
					double raw = Math.max(0.0D, (heightFactor * scale - obstructions * 0.3D) * weatherMult);
					int eu = (int) Math.min(type.nominalProduction(), Math.round(raw));
					if (eu > 0) {
						produced = Math.min(eu, maxStorage - be.storedEu);
						be.storedEu += produced;
						dirty = true;
					}
				}
			}
		}

		be.currentProduction = produced;

		// Charge battery/electric item placed in charge slot
		if (be.storedEu > 0) {
			ItemStack chargeStack = be.items.get(SLOT_CHARGE);
			if (!chargeStack.isEmpty() && chargeStack.getItem() instanceof IElectricItem) {
				int transferred = EuItemHelper.charge(chargeStack, Math.min(be.storedEu, type.tier().maxPacket()), type.tier().level(), false);
				if (transferred > 0) {
					be.storedEu -= transferred;
					dirty = true;
				}
			}
		}

		// Emit EU into adjacent cables / sinks
		if (be.storedEu > 0) {
			int packet = type.tier().maxPacket();
			int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, packet, be.storedEu);
			if (emitted > 0) {
				be.storedEu -= emitted;
				dirty = true;
			}
		}

		boolean isActive = produced > 0 || be.fuelBurnTicks > 0;
		if (state.getValue(Ic2GeneratorBlock.ACTIVE) != isActive) {
			serverLevel.setBlock(pos, state.setValue(Ic2GeneratorBlock.ACTIVE, isActive), Block.UPDATE_ALL);
		}
		if (isActive && type.sound() != null) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, type.sound(), SoundSource.BLOCKS, 0.35F, 1.0F);
				be.soundTimer = 50;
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
		return this.getGeneratorType().tier().maxPacket();
	}

	@Override
	public int getAvailableEu() {
		return this.storedEu;
	}

	@Override
	public Component getEuReaderReport() {
		GeneratorType type = this.getGeneratorType();
		return Component.literal(String.format(
			"%s | +%d EU/t | Buffer: %,d / %,d EU (%s)",
			this.getDefaultName().getString(),
			this.currentProduction,
			this.storedEu,
			type.maxStorage(),
			type.tier().shortName()
		)).withStyle(type.tier().color());
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir." + this.getGeneratorType().id());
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
		return Ic2GeneratorMenu.forServer(this.getGeneratorType(), containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.storedEu = input.getIntOr("StoredEu", 0);
		this.fuelBurnTicks = input.getIntOr("FuelBurn", 0);
		this.maxFuelBurnTicks = input.getIntOr("MaxFuelBurn", 0);
		this.lavaMb = input.getIntOr("LavaMb", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("StoredEu", this.storedEu);
		output.putInt("FuelBurn", this.fuelBurnTicks);
		output.putInt("MaxFuelBurn", this.maxFuelBurnTicks);
		output.putInt("LavaMb", this.lavaMb);
	}
}
