package com.okoro4ok.ir.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.okoro4ok.ir.client.inventory.ExpandableInventoryController;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
	private int ir$lastMouseX;
	private int ir$lastMouseY;

	protected InventoryScreenMixin(
		final InventoryMenu menu,
		final RecipeBookComponent<?> recipeBookComponent,
		final Inventory inventory,
		final Component title
	) {
		super(menu, recipeBookComponent, inventory, title);
	}

	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void ir$captureBackgroundMouse(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float partialTick,
		final CallbackInfo ci
	) {
		this.ir$lastMouseX = mouseX;
		this.ir$lastMouseY = mouseY;
	}

	// Why: Fabric API has no hook to replace the Survival inventory background texture with an animated expandable layout.
	// Fallback: switch to a Fabric screen background event if added in a future version.
	@WrapOperation(
		method = "extractBackground",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
		)
	)
	private void ir$renderExpandableInventoryBackground(
		final GuiGraphicsExtractor graphics,
		final RenderPipeline pipeline,
		final Identifier texture,
		final int x,
		final int y,
		final float u,
		final float v,
		final int width,
		final int height,
		final int textureWidth,
		final int textureHeight,
		final Operation<Void> original
	) {
		ExpandableInventoryController.renderBackground(graphics, x, y, this.ir$lastMouseX, this.ir$lastMouseY, this.menu);
	}

	// Why: Shift the vanilla recipe book button to the right so it does not overlap the +/- inventory expansion toggle.
	// Fallback: remove if the toggle button is moved elsewhere.
	@ModifyReturnValue(method = "getRecipeBookButtonPosition", at = @At("RETURN"))
	private ScreenPosition ir$moveRecipeBookButtonClearOfToggle(final ScreenPosition original) {
		return new ScreenPosition(this.leftPos + 148, this.height / 2 - 22);
	}

	// Why: Keep the "Crafting" label aligned above the sliding 2x2 crafting grid.
	// Fallback: remove if crafting grid stays stationary.
	@Inject(method = "extractLabels", at = @At("HEAD"))
	private void ir$alignCraftingLabel(final GuiGraphicsExtractor graphics, final int xm, final int ym, final CallbackInfo ci) {
		this.titleLabelX = 97 + ExpandableInventoryController.getCraftingOffsetX();
	}

	// Why: Draw tooltips for the +/- toggle, dot mode buttons, and stub extra slots when hovering them.
	// Fallback: Fabric ScreenEvents.afterRender could also draw tooltips if needed.
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ir$renderExpandableTooltips(
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float partialTick,
		final CallbackInfo ci
	) {
		ExpandableInventoryController.renderTooltips(graphics, this.leftPos, this.topPos, mouseX, mouseY, this.menu);
	}

	// Why: Complete click handling on the +/- and mode-switch dot buttons.
	// Fallback: replace with custom Screen widgets if all extra slots become server-backed widgets.
	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void ir$handleExpandableMouseReleased(final MouseButtonEvent event, final CallbackInfoReturnable<Boolean> cir) {
		if (ExpandableInventoryController.mouseReleased(this.leftPos, this.topPos, event.x(), event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}
}
