package com.okoro4ok.ir.client.mixin;

import com.okoro4ok.ir.client.inventory.ExpandableInventoryController;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
	@Shadow
	private boolean hasClickedOutside;

	@Shadow
	public abstract boolean isInventoryOpen();

	protected CreativeModeInventoryScreenMixin(
		final CreativeModeInventoryScreen.ItemPickerMenu menu,
		final Inventory inventory,
		final Component title
	) {
		super(menu, inventory, title);
	}

	// Why: Draw the +/- toggle button and animated rollout extra accessory panel on Creative's Survival Inventory tab.
	// Fallback: switch to a Fabric creative screen background event if added.
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void ir$renderCreativeExpandablePanel(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float partialTick,
		final CallbackInfo ci
	) {
		if (this.isInventoryOpen() && this.minecraft != null && this.minecraft.player != null) {
			ExpandableInventoryController.renderCreativeBackground(
				graphics,
				this.leftPos,
				this.topPos,
				mouseX,
				mouseY,
				this.minecraft.player.inventoryMenu
			);
		}
	}

	// Why: Render tooltips for the mode-switch dots, empty cosmetic slots, and stub accessory slots in Creative inventory.
	// Fallback: Fabric ScreenEvents.afterRender could also draw tooltips.
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ir$renderCreativeExpandableTooltips(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float partialTick,
		final CallbackInfo ci
	) {
		if (this.isInventoryOpen() && this.minecraft != null && this.minecraft.player != null) {
			ExpandableInventoryController.renderCreativeTooltips(
				graphics,
				this.leftPos,
				this.topPos,
				mouseX,
				mouseY,
				this.minecraft.player.inventoryMenu,
				this.menu.getCarried()
			);
		}
	}

	// Why: Handle left clicks on the Creative +/- toggle button and mode-switch dot buttons before tab/slot clicks.
	// Fallback: replace with Screen widgets if all extra slots become widgets.
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void ir$handleCreativeExpandableMouseClicked(
		final MouseButtonEvent event,
		final boolean doubleClick,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (this.isInventoryOpen()
			&& ExpandableInventoryController.creativeMouseClicked(this.leftPos, this.topPos, event.x(), event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}

	// Why: Complete left clicks on the Creative +/- toggle button and mode-switch dot buttons.
	// Fallback: replace with Screen widgets if all extra slots become widgets.
	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void ir$handleCreativeExpandableMouseReleased(final MouseButtonEvent event, final CallbackInfoReturnable<Boolean> cir) {
		if (this.isInventoryOpen()
			&& ExpandableInventoryController.creativeMouseReleased(this.leftPos, this.topPos, event.x(), event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}

	// Why: Prevent clicks inside the expanded right-side accessory drawer from counting as "outside" and dropping items.
	// Fallback: none in Fabric API.
	@Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
	private void ir$allowClicksInsideCreativePanel(
		final double mx,
		final double my,
		final int xo,
		final int yo,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ()
			&& this.isInventoryOpen()
			&& ExpandableInventoryController.isInsideCreativePanel(xo, yo, mx, my)) {
			this.hasClickedOutside = false;
			cir.setReturnValue(false);
		}
	}
}
