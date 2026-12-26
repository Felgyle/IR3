package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.GeneratorType;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.energy.IElectricItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for all Stage 1 IC2 Classic Generators with pixel-exact per-GUI slot coordinates.
 */
public class Ic2GeneratorMenu extends AbstractContainerMenu {
	private static final int CONTAINER_SLOTS = Ic2GeneratorBlockEntity.CONTAINER_SIZE;
	private static final int DATA_COUNT = 7;

	public enum Layout {
		STANDARD,   // Generator: charge (65,17), fuel (65,53)
		GEOTHERMAL, // Geo: fuel/lava (65,17), empty out (65,53), charge (131,36)
		SOLAR,      // Solar/Wind: charge (80,26)
		WATER_MILL  // Water Mill: charge (80,17), water in (80,53), empty out (103,53)
	}

	private final Container container;
	private final ContainerData data;
	private final Layout layout;

	public static Ic2GeneratorMenu clientStandard(final int id, final Inventory inv) {
		return new Ic2GeneratorMenu(Ic2Menus.GENERATOR, Layout.STANDARD, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2GeneratorMenu clientGeothermal(final int id, final Inventory inv) {
		return new Ic2GeneratorMenu(Ic2Menus.GEOTHERMAL, Layout.GEOTHERMAL, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2GeneratorMenu clientSolar(final int id, final Inventory inv) {
		return new Ic2GeneratorMenu(Ic2Menus.SOLAR, Layout.SOLAR, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2GeneratorMenu clientWaterMill(final int id, final Inventory inv) {
		return new Ic2GeneratorMenu(Ic2Menus.WATER_MILL, Layout.WATER_MILL, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2GeneratorMenu forServer(
		final GeneratorType type,
		final int id,
		final Inventory inv,
		final Container container,
		final ContainerData data
	) {
		return switch (type) {
			case GEOTHERMAL, THERMAL_GENERATOR, LIQUID_FUEL_GENERATOR -> new Ic2GeneratorMenu(Ic2Menus.GEOTHERMAL, Layout.GEOTHERMAL, id, inv, container, data);
			case SOLAR, LV_SOLAR, MV_SOLAR, HV_SOLAR, WIND_MILL, WIND_TURBINE -> new Ic2GeneratorMenu(Ic2Menus.SOLAR, Layout.SOLAR, id, inv, container, data);
			case WATER_MILL, LV_WATER_MILL, MV_WATER_MILL, HV_WATER_MILL, OCEAN_GENERATOR, WAVE_GENERATOR -> new Ic2GeneratorMenu(Ic2Menus.WATER_MILL, Layout.WATER_MILL, id, inv, container, data);
			default -> new Ic2GeneratorMenu(Ic2Menus.GENERATOR, Layout.STANDARD, id, inv, container, data);
		};
	}

	public Ic2GeneratorMenu(
		final MenuType<Ic2GeneratorMenu> menuType,
		final Layout layout,
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data
	) {
		super(menuType, containerId);
		checkContainerSize(container, CONTAINER_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		this.layout = layout;
		container.startOpen(playerInventory.player);

		int chargeX;
		int chargeY;
		int fuelX;
		int fuelY;
		int outX;
		int outY;
		switch (layout) {
			case GEOTHERMAL -> {
				chargeX = 131; chargeY = 36;
				fuelX = 65; fuelY = 17;
				outX = 65; outY = 53;
			}
			case SOLAR -> {
				chargeX = 80; chargeY = 26;
				fuelX = -2000; fuelY = -2000;
				outX = -2000; outY = -2000;
			}
			case WATER_MILL -> {
				chargeX = 80; chargeY = 17;
				fuelX = 80; fuelY = 53;
				outX = 103; outY = 53;
			}
			default -> {
				chargeX = 65; chargeY = 17;
				fuelX = 65; fuelY = 53;
				outX = -2000; outY = -2000;
			}
		}

		this.addSlot(new Slot(container, Ic2GeneratorBlockEntity.SLOT_CHARGE, chargeX, chargeY) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.getItem() instanceof IElectricItem;
			}
		});
		this.addSlot(new Slot(container, Ic2GeneratorBlockEntity.SLOT_FUEL, fuelX, fuelY) {
			@Override
			public boolean isActive() {
				return Ic2GeneratorMenu.this.layout != Layout.SOLAR;
			}
		});
		this.addSlot(new Slot(container, Ic2GeneratorBlockEntity.SLOT_OUTPUT, outX, outY) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}

			@Override
			public boolean isActive() {
				return Ic2GeneratorMenu.this.layout == Layout.GEOTHERMAL || Ic2GeneratorMenu.this.layout == Layout.WATER_MILL;
			}
		});

		this.addStandardInventorySlots(playerInventory, 8, 84);
		this.addDataSlots(data);
	}

	public Layout getLayout() {
		return this.layout;
	}

	public int getStoredEu() {
		return this.data.get(0);
	}

	public int getMaxEu() {
		return Math.max(1, this.data.get(1));
	}

	public int getBurnTicks() {
		return this.data.get(2);
	}

	public int getMaxBurnTicks() {
		return Math.max(1, this.data.get(3));
	}

	public int getLavaMb() {
		return this.data.get(4);
	}

	public int getProduction() {
		return this.data.get(5);
	}

	public GeneratorType getGeneratorType() {
		return GeneratorType.byOrdinal(this.data.get(6));
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			moved = stack.copy();
			if (index < CONTAINER_SLOTS) {
				if (!this.moveItemStackTo(stack, CONTAINER_SLOTS, CONTAINER_SLOTS + 36, true)) {
					return ItemStack.EMPTY;
				}
			} else if (stack.getItem() instanceof IElectricItem) {
				if (!this.moveItemStackTo(stack, Ic2GeneratorBlockEntity.SLOT_CHARGE, Ic2GeneratorBlockEntity.SLOT_CHARGE + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else if (this.layout != Layout.SOLAR) {
				if (!this.moveItemStackTo(stack, Ic2GeneratorBlockEntity.SLOT_FUEL, Ic2GeneratorBlockEntity.SLOT_FUEL + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				return ItemStack.EMPTY;
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return moved;
	}
}
