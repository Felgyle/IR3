package com.felgyle.ir.ic2.menu;

import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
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
import org.jspecify.annotations.Nullable;

/**
 * Shared container menu for all IC2 Classic Stage 5–8 specialized machines, utilities, armor configurator,
 * industrial worktable, toolbox, and transport tube filters.
 *
 * ContainerData layout (8 ints):
 * 0..1: storedEu (32-bit split)
 * 2..3: maxEu (32-bit split)
 * 4: progress (or fluid mB / heat)
 * 5: maxProgress (or fluid capacity)
 * 6: mode / extra value 1 (e.g., trade index, depth Y, selected target)
 * 7: extra value 2 (e.g., rate EU/t, count, fluid type ordinal)
 */
public class Ic2GenericMachineMenu extends AbstractContainerMenu {
	public static final int DATA_COUNT = 8;

	@FunctionalInterface
	public interface ButtonHandler {
		void onButtonClick(Player player, int buttonId);
	}

	private final Ic2PanelLayout layout;
	private final Container container;
	private final ContainerData data;
	private final @Nullable ButtonHandler buttonHandler;

	public static Ic2GenericMachineMenu client(
		final MenuType<Ic2GenericMachineMenu> menuType,
		final Ic2PanelLayout layout,
		final int containerId,
		final Inventory playerInventory
	) {
		return new Ic2GenericMachineMenu(
			menuType,
			layout,
			containerId,
			playerInventory,
			new SimpleContainer(layout.containerSize()),
			new SimpleContainerData(DATA_COUNT),
			null
		);
	}

	public Ic2GenericMachineMenu(
		final MenuType<Ic2GenericMachineMenu> menuType,
		final Ic2PanelLayout layout,
		final int containerId,
		final Inventory playerInventory,
		final Container container,
		final ContainerData data,
		final @Nullable ButtonHandler buttonHandler
	) {
		super(menuType, containerId);
		checkContainerSize(container, layout.containerSize());
		checkContainerDataCount(data, DATA_COUNT);
		this.layout = layout;
		this.container = container;
		this.data = data;
		this.buttonHandler = buttonHandler;
		container.startOpen(playerInventory.player);

		for (Ic2PanelLayout.SlotSpec spec : layout.slots()) {
			this.addSlot(new Slot(container, spec.index(), spec.x(), spec.y()) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return switch (spec.role()) {
						case OUTPUT -> false;
						case BATTERY -> stack.getItem() instanceof IElectricItem;
						case ARMOR -> stack.getItem() instanceof Ic2ElectricArmorItem;
						case MODULE -> container.canPlaceItem(spec.index(), stack);
						case INPUT -> container.canPlaceItem(spec.index(), stack);
					};
				}

				@Override
				public int getMaxStackSize(final ItemStack stack) {
					return (spec.role() == Ic2PanelLayout.SlotRole.ARMOR || spec.role() == Ic2PanelLayout.SlotRole.MODULE)
						? 1
						: super.getMaxStackSize(stack);
				}
			});
		}

		// Spacious player inventory band (matches 176x188 panel: dedicated control strip at y=74..92)
		this.addStandardInventorySlots(playerInventory, 8, 106);
		this.addDataSlots(data);
	}

	public Ic2PanelLayout getLayout() {
		return this.layout;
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

	public int getModeValue() {
		return this.data.get(6);
	}

	public int getExtraValue() {
		return this.data.get(7);
	}

	@Override
	public boolean clickMenuButton(final Player player, final int id) {
		if (this.buttonHandler != null) {
			this.buttonHandler.onButtonClick(player, id);
			return true;
		}
		return false;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.container.stopOpen(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		ItemStack moved = ItemStack.EMPTY;
		int count = this.layout.containerSize();
		Slot slot = this.slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			moved = stack.copy();
			if (index < count) {
				if (!this.moveItemStackTo(stack, count, count + 36, true)) {
					return ItemStack.EMPTY;
				}
			} else {
				boolean inserted = false;
				for (int i = 0; i < count; i++) {
					Slot target = this.slots.get(i);
					if (target.mayPlace(stack) && this.moveItemStackTo(stack, i, i + 1, false)) {
						inserted = true;
						if (stack.isEmpty()) {
							break;
						}
					}
				}
				if (!inserted) {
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
