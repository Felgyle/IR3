package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * IC2 Classic Toolbox: portable 9-slot tool bag saved directly via {@link DataComponents#CONTAINER}!
 */
public class ToolboxItem extends Item {
	public ToolboxItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack bagStack = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			NonNullList<ItemStack> initial = NonNullList.withSize(9, ItemStack.EMPTY);
			ItemContainerContents contents = bagStack.get(DataComponents.CONTAINER);
			if (contents != null) {
				contents.copyInto(initial);
			}
			SimpleContainer inv = new SimpleContainer(9) {
				@Override
				public boolean canPlaceItem(final int slot, final ItemStack stack) {
					return !(stack.getItem() instanceof ToolboxItem);
				}

				@Override
				public void setChanged() {
					super.setChanged();
					NonNullList<ItemStack> saved = NonNullList.withSize(9, ItemStack.EMPTY);
					for (int i = 0; i < 9; i++) {
						saved.set(i, this.getItem(i));
					}
					bagStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(saved));
				}

				@Override
				public void stopOpen(final net.minecraft.world.entity.ContainerUser user) {
					this.setChanged();
					super.stopOpen(user);
				}
			};
			for (int i = 0; i < 9; i++) {
				inv.setItem(i, initial.get(i));
			}
			player.openMenu(new SimpleMenuProvider(
				(id, playerInv, p) -> new Ic2GenericMachineMenu(
					Ic2Menus.TOOLBOX,
					Ic2PanelLayout.TOOLBOX,
					id,
					playerInv,
					inv,
					new SimpleContainerData(Ic2GenericMachineMenu.DATA_COUNT),
					null
				),
				bagStack.getHoverName()
			));
		}
		return InteractionResult.SUCCESS;
	}
}
