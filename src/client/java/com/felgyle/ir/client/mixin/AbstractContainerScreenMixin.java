package com.felgyle.ir.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.felgyle.ir.client.ModKeyBindings;
import com.felgyle.ir.client.gui.MailboxScreen;
import com.felgyle.ir.client.inventory.ContainerScreenBounds;
import com.felgyle.ir.client.inventory.ExpandableInventoryController;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.network.ExtraMechanicsNetworking;
import com.felgyle.ir.world.item.PlushieItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ContainerScreenBounds {
	@Shadow
	protected int leftPos;

	@Shadow
	protected int topPos;

	@Shadow
	protected int imageWidth;

	@Override
	public int ir$getLeftPos() {
		return this.leftPos;
	}

	@Override
	public int ir$getTopPos() {
		return this.topPos;
	}

	@Override
	public int ir$getImageWidth() {
		return this.imageWidth;
	}

	@Shadow
	protected @Nullable Slot hoveredSlot;

	// Why: Slot.x/y are final in vanilla; position shifted crafting slots (Survival) and docked cosmetic slots (Creative) without reflection.
	// Fallback: none in Fabric API; keep isolated in this thin client Mixin.
	@ModifyExpressionValue(
		method = "extractSlot",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;x:I")
	)
	private int ir$adjustSlotRenderX(
		final int original,
		final GuiGraphicsExtractor graphics,
		final Slot slot,
		final int mouseX,
		final int mouseY
	) {
		return ExpandableInventoryController.adjustSlotX((AbstractContainerScreen<?>) (Object) this, slot, original);
	}

	@ModifyExpressionValue(
		method = "extractSlot",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;y:I")
	)
	private int ir$adjustSlotRenderY(
		final int original,
		final GuiGraphicsExtractor graphics,
		final Slot slot,
		final int mouseX,
		final int mouseY
	) {
		return ExpandableInventoryController.adjustSlotY((AbstractContainerScreen<?>) (Object) this, slot, original);
	}

	// Why: Hide vanilla offhand empty-shield icon on InventoryScreen because our custom inventory texture draws the hand icon.
	// Fallback: none in Fabric API; keep isolated in this thin client Mixin.
	@ModifyExpressionValue(
		method = "extractSlot",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getNoItemIcon()Lnet/minecraft/resources/Identifier;")
	)
	private @Nullable Identifier ir$hideVanillaOffhandIcon(
		final @Nullable Identifier original,
		final GuiGraphicsExtractor graphics,
		final Slot slot,
		final int mouseX,
		final int mouseY
	) {
		return ExpandableInventoryController.filterNoItemIcon((AbstractContainerScreen<?>) (Object) this, slot, original);
	}

	// Why: Keep back slot highlight aligned with shifted/docked slots, and hide it on Mailbox Sun/Moon food slots.
	// Fallback: none in Fabric API.
	@Inject(method = "extractSlotHighlightBack", at = @At("HEAD"), cancellable = true)
	private void ir$hideMailboxFoodHighlightBack(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if ((Object) this instanceof MailboxScreen && this.hoveredSlot != null
			&& (this.hoveredSlot.index == MailboxBlockEntity.DAY_FOOD_SLOT
				|| this.hoveredSlot.index == MailboxBlockEntity.NIGHT_FOOD_SLOT
				|| this.hoveredSlot.index == MailboxBlockEntity.SNAIL_FOOD_SLOT)) {
			ci.cancel();
		}
	}

	@ModifyExpressionValue(
		method = "extractSlotHighlightBack",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;x:I")
	)
	private int ir$adjustSlotHighlightBackX(final int original) {
		return ExpandableInventoryController.adjustSlotX((AbstractContainerScreen<?>) (Object) this, this.hoveredSlot, original);
	}

	@ModifyExpressionValue(
		method = "extractSlotHighlightBack",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;y:I")
	)
	private int ir$adjustSlotHighlightBackY(final int original) {
		return ExpandableInventoryController.adjustSlotY((AbstractContainerScreen<?>) (Object) this, this.hoveredSlot, original);
	}

	// Why: Keep front slot highlight aligned with shifted/docked slots, and hide it on Mailbox Sun/Moon food slots.
	// Fallback: none in Fabric API.
	@Inject(method = "extractSlotHighlightFront", at = @At("HEAD"), cancellable = true)
	private void ir$hideMailboxFoodHighlightFront(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if ((Object) this instanceof MailboxScreen && this.hoveredSlot != null
			&& (this.hoveredSlot.index == MailboxBlockEntity.DAY_FOOD_SLOT
				|| this.hoveredSlot.index == MailboxBlockEntity.NIGHT_FOOD_SLOT
				|| this.hoveredSlot.index == MailboxBlockEntity.SNAIL_FOOD_SLOT)) {
			ci.cancel();
		}
	}
	@ModifyExpressionValue(
		method = "extractSlotHighlightFront",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;x:I")
	)
	private int ir$adjustSlotHighlightFrontX(final int original) {
		return ExpandableInventoryController.adjustSlotX((AbstractContainerScreen<?>) (Object) this, this.hoveredSlot, original);
	}

	@ModifyExpressionValue(
		method = "extractSlotHighlightFront",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;y:I")
	)
	private int ir$adjustSlotHighlightFrontY(final int original) {
		return ExpandableInventoryController.adjustSlotY((AbstractContainerScreen<?>) (Object) this, this.hoveredSlot, original);
	}

	// Why: Keep mouse hover and click hit-testing aligned with shifted/docked slots.
	// Fallback: none in Fabric API.
	@ModifyExpressionValue(
		method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;x:I")
	)
	private int ir$adjustSlotHoverX(final int original, final Slot slot, final double xm, final double ym) {
		return ExpandableInventoryController.adjustSlotX((AbstractContainerScreen<?>) (Object) this, slot, original);
	}

	@ModifyExpressionValue(
		method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/Slot;y:I")
	)
	private int ir$adjustSlotHoverY(final int original, final Slot slot, final double xm, final double ym) {
		return ExpandableInventoryController.adjustSlotY((AbstractContainerScreen<?>) (Object) this, slot, original);
	}

	// Why: Prevent the hat/mask slot behind the 7x7 mode-switch dot from highlighting when hovering the dot itself.
	// Fallback: none in Fabric API.
	@Inject(method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z", at = @At("HEAD"), cancellable = true)
	private void ir$suppressSlotHoverUnderModeDot(
		final Slot slot,
		final double xm,
		final double ym,
		final CallbackInfoReturnable<Boolean> cir
	) {
		if (ExpandableInventoryController.isHoveringModeDot((AbstractContainerScreen<?>) (Object) this, this.leftPos, this.topPos, xm, ym)) {
			cir.setReturnValue(false);
		}
	}

	// Why: Draw the 7x7 mode-switch dot buttons above slots (so equipped items in the corner do not cover them)
	// and below the dragged cursor item and tooltips.
	// Fallback: replace with custom Screen widgets if all extra slots become widgets.
	@Inject(method = "extractContents", at = @At("TAIL"))
	private void ir$renderModeDotsAboveSlots(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float partialTick,
		final CallbackInfo ci
	) {
		ExpandableInventoryController.renderForegroundButtons((AbstractContainerScreen<?>) (Object) this, graphics, this.leftPos, this.topPos, mouseX, mouseY);
	}

	// Why: Capture mouse clicks on the Survival +/- and mode-switch dot buttons before slot click handling runs.
	// Fallback: replace with custom Screen widgets if all extra slots become server-backed widgets.
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void ir$handleExpandableMouseClicked(
		final MouseButtonEvent event,
		final boolean doubleClick,
		final CallbackInfoReturnable<Boolean> cir
	) {
		Object self = this;
		if (self instanceof InventoryScreen
			&& ExpandableInventoryController.mouseClicked(this.leftPos, this.topPos, event.x(), event.y(), event.button())) {
			cir.setReturnValue(true);
			return;
		}
		if (!(self instanceof CreativeModeInventoryScreen)) {
			boolean capeTogglePressed = ModKeyBindings.PLUSHIE_CAPE_TOGGLE != null
				? ModKeyBindings.PLUSHIE_CAPE_TOGGLE.matchesMouse(event)
				: Minecraft.getInstance().options.keyPickItem.matchesMouse(event);
			if (capeTogglePressed) {
				AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) self;
				if (screen.getMenu().getCarried().getItem() instanceof PlushieItem) {
					ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieItemCapePayload(screen.getMenu().containerId, -1));
					cir.setReturnValue(true);
				} else if (this.hoveredSlot != null && this.hoveredSlot.getItem().getItem() instanceof PlushieItem) {
					ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieItemCapePayload(screen.getMenu().containerId, this.hoveredSlot.index));
					cir.setReturnValue(true);
				}
			}
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void ir$handleIrContainerKeyPressed(final KeyEvent event, final CallbackInfoReturnable<Boolean> cir) {
		Object self = this;
		if (self instanceof InventoryScreen
			&& ModKeyBindings.TOGGLE_EXPANDED_INVENTORY != null
			&& !ModKeyBindings.TOGGLE_EXPANDED_INVENTORY.isUnbound()
			&& ModKeyBindings.TOGGLE_EXPANDED_INVENTORY.matches(event)) {
			ExpandableInventoryController.toggleExpanded();
			cir.setReturnValue(true);
			return;
		}
		if (!(self instanceof CreativeModeInventoryScreen)
			&& ModKeyBindings.PLUSHIE_CAPE_TOGGLE != null
			&& !ModKeyBindings.PLUSHIE_CAPE_TOGGLE.isUnbound()
			&& ModKeyBindings.PLUSHIE_CAPE_TOGGLE.matches(event)) {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) self;
			if (screen.getMenu().getCarried().getItem() instanceof PlushieItem) {
				ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieItemCapePayload(screen.getMenu().containerId, -1));
				cir.setReturnValue(true);
			} else if (this.hoveredSlot != null && this.hoveredSlot.getItem().getItem() instanceof PlushieItem) {
				ClientPlayNetworking.send(new ExtraMechanicsNetworking.TogglePlushieItemCapePayload(screen.getMenu().containerId, this.hoveredSlot.index));
				cir.setReturnValue(true);
			}
		}
	}
}
