package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.item.UpgradeItem;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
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
 * Container menu for all Stage 1 IC2 Classic Electric Machines
 * (standard 1-in/1-out/4-upgrade machines AND dual-slot Induction Furnace).
 */
public class Ic2MachineMenu extends AbstractContainerMenu {
	private static final int CONTAINER_SLOTS = Ic2MachineBlockEntity.CONTAINER_SIZE;
	private static final int DATA_COUNT = 8;

	private final Container container;
	private final ContainerData data;
	private final boolean induction;

	public static Ic2MachineMenu clientStandard(final int id, final Inventory inv) {
		return new Ic2MachineMenu(Ic2Menus.MACHINE, false, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2MachineMenu clientInduction(final int id, final Inventory inv) {
		return new Ic2MachineMenu(Ic2Menus.INDUCTION_FURNACE, true, id, inv, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public static Ic2MachineMenu forServer(
		final Ic2MachineType type,
		final int id,
		final Inventory inv,
		final Container container,
		final ContainerData data
	) {
		boolean ind = type.isInduction();
		return new Ic2MachineMenu(ind ? Ic2Menus.INDUCTION_FURNACE : Ic2Menus.MACHINE, ind, id, inv, container, data);
	}

	public Ic2MachineMenu(
		final MenuType<Ic2MachineMenu> menuType,
		final boolean induction,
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
		this.induction = induction;
		container.startOpen(playerInventory.player);

		// Slot 0: Input 1
		this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_INPUT_1, induction ? 47 : 56, 17));
		// Slot 1: Input 2 (Induction Furnace only)
		this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_INPUT_2, induction ? 65 : -2000, induction ? 17 : -2000) {
			@Override
			public boolean isActive() {
				return Ic2MachineMenu.this.induction;
			}
		});
		// Slot 2: Battery discharge slot
		this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_BATTERY, 56, 53) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.getItem() instanceof IElectricItem;
			}
		});
		// Slot 3: Output 1
		this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_OUTPUT_1, induction ? 113 : 116, 35) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}
		});
		// Slot 4: Output 2 (Induction Furnace only)
		this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_OUTPUT_2, induction ? 131 : -2000, induction ? 35 : -2000) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}

			@Override
			public boolean isActive() {
				return Ic2MachineMenu.this.induction;
			}
		});

		// Slots 5..8: 4 Upgrade slots on right column (152, 8..62; 2 slots on Induction Furnace)
		for (int i = 0; i < Ic2MachineBlockEntity.UPGRADE_SLOTS; i++) {
			final int idx = i;
			int sx = (!induction || idx < 2) ? 152 : -2000;
			int sy = (!induction || idx < 2) ? (8 + idx * 18) : -2000;
			this.addSlot(new Slot(container, Ic2MachineBlockEntity.SLOT_UPGRADE_START + idx, sx, sy) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return stack.getItem() instanceof UpgradeItem;
				}

				@Override
				public boolean isActive() {
					return !Ic2MachineMenu.this.induction || idx < 2;
				}
			});
		}

		this.addStandardInventorySlots(playerInventory, 8, 84);
		this.addDataSlots(data);
	}

	public boolean isInduction() {
		return this.induction;
	}

	public int getStoredEu() {
		return (this.data.get(0) & 0xFFFF) | ((this.data.get(1) & 0xFFFF) << 16);
	}

	public int getMaxEu() {
		return Math.max(1, (this.data.get(2) & 0xFFFF) | ((this.data.get(3) & 0xFFFF) << 16));
	}

	public int getProgress() {
		return this.data.get(4);
	}

	public int getMaxProgress() {
		return Math.max(1, this.data.get(5));
	}

	public int getHeat() {
		return this.data.get(6);
	}

	public Ic2MachineType getMachineType() {
		return this.induction ? Ic2MachineType.INDUCTION_FURNACE : Ic2MachineType.byOrdinal(this.data.get(7));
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
			} else if (stack.getItem() instanceof UpgradeItem) {
				int endUpg = this.induction
					? Ic2MachineBlockEntity.SLOT_UPGRADE_START + 2
					: Ic2MachineBlockEntity.SLOT_UPGRADE_START + 4;
				if (!this.moveItemStackTo(stack, Ic2MachineBlockEntity.SLOT_UPGRADE_START, endUpg, false)) {
					return ItemStack.EMPTY;
				}
			} else if (stack.getItem() instanceof IElectricItem) {
				if (!this.moveItemStackTo(stack, Ic2MachineBlockEntity.SLOT_BATTERY, Ic2MachineBlockEntity.SLOT_BATTERY + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				int endIn = this.induction ? 2 : 1;
				if (!this.moveItemStackTo(stack, 0, endIn, false)) {
					return ItemStack.EMPTY;
				}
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
