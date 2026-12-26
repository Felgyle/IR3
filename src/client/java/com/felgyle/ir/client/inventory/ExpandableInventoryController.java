package com.felgyle.ir.client.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.mixin.AbstractRecipeBookScreenAccessor;
import com.felgyle.ir.cosmetic.CosmeticEquipmentContainer;
import com.felgyle.ir.cosmetic.CosmeticSlotType;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Controls the expandable accessory panel in both Survival ({@link InventoryScreen}) and
 * Creative ({@link CreativeModeInventoryScreen} inventory tab): smooth bottom-to-top rollout animation,
 * toggle button states, mode-switch dot buttons, crafting grid shift, cosmetic slot visibility,
 * and remaining stub accessory slot tooltips.
 */
public final class ExpandableInventoryController {
	private static final Identifier TEX_COLLAPSED = IndustrialReNew.id("textures/gui/inventory/invnoexp.png");
	private static final Identifier[] TEX_EXPANDED = new Identifier[]{
		IndustrialReNew.id("textures/gui/inventory/exp0.png"),
		IndustrialReNew.id("textures/gui/inventory/exp1.png"),
		IndustrialReNew.id("textures/gui/inventory/exp2.png"),
		IndustrialReNew.id("textures/gui/inventory/exp3.png"),
		IndustrialReNew.id("textures/gui/inventory/exp4.png"),
		IndustrialReNew.id("textures/gui/inventory/exp5.png"),
		IndustrialReNew.id("textures/gui/inventory/exp6.png"),
		IndustrialReNew.id("textures/gui/inventory/exp7.png"),
		IndustrialReNew.id("textures/gui/inventory/exp8.png"),
		IndustrialReNew.id("textures/gui/inventory/exp9.png"),
		IndustrialReNew.id("textures/gui/inventory/exp10.png"),
		IndustrialReNew.id("textures/gui/inventory/exp11.png")
	};

	private static final Identifier PLUS_NORMAL = IndustrialReNew.id("textures/gui/inventory/plus_btn_normal.png");
	private static final Identifier PLUS_HOVER = IndustrialReNew.id("textures/gui/inventory/plus_btn_hover.png");
	private static final Identifier PLUS_PRESSED = IndustrialReNew.id("textures/gui/inventory/plus_btn_pressed.png");
	private static final Identifier MINUS_NORMAL = IndustrialReNew.id("textures/gui/inventory/minus_btn_normal.png");
	private static final Identifier MINUS_HOVER = IndustrialReNew.id("textures/gui/inventory/minus_btn_hover.png");
	private static final Identifier MINUS_PRESSED = IndustrialReNew.id("textures/gui/inventory/minus_btn_pressed.png");
	private static final Identifier SMALL_DOTS = IndustrialReNew.id("textures/gui/inventory/smll_btn_all.png");

	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 166;
	// Artist's exp0..5 PNGs start at u=2 (x=2..177), whereas invnoexp.png starts at u=0 (x=0..175).
	private static final float EXP_U_OFFSET = 2.0F;
	private static final int PANEL_BG_COLOR = 0xFFC6C6C6;
	private static final int BORDER_BLACK = 0xFF000000;
	private static final int BORDER_LIGHT = 0xFFFFFFFF;
	private static final int BORDER_DARK = 0xFF555555;
	private static final int SLOT_BG_COLOR = 0xFF8B8B8B;
	private static final int SLOT_HOVER_COLOR = 0x55FFFFFF;

	// Survival layout constants
	private static final int CRAFTING_SHIFT_PX = 18;
	private static final int TOGGLE_BTN_BASE_X = 97;
	private static final int TOGGLE_BTN_Y = 63;
	private static final int TOGGLE_BTN_SIZE = 16;

	private static final int LEFT_HEAD_DOT_X = 88;
	private static final int LEFT_HEAD_DOT_Y = 6;
	private static final int RIGHT_HEAD_DOT_X = 107;
	private static final int RIGHT_HEAD_DOT_Y = 6;
	private static final int BACK_DOT_X = 89;
	private static final int BACK_DOT_Y = 23;
	private static final int DOT_SIZE = 7;

	// Creative Survival-Inventory tab layout constants (side drawer docked seamlessly to right edge of 195x136 window)
	private static final int CREATIVE_TOGGLE_X = 131;
	private static final int CREATIVE_TOGGLE_Y = 20;
	private static final int CREATIVE_PANEL_X = 192;
	private static final int CREATIVE_PANEL_Y = 4;
	private static final int CREATIVE_PANEL_W = 48;
	private static final int CREATIVE_PANEL_H = 82;
	private static final int CREATIVE_SLOTS_ORIGIN_X = 196;
	private static final int CREATIVE_SLOTS_ORIGIN_Y = 9;
	private static final int CREATIVE_LEFT_HEAD_X = 197;
	private static final int CREATIVE_RIGHT_HEAD_X = 216;
	private static final int CREATIVE_TOP_ROW_Y = 10;
	private static final int CREATIVE_LEFT_HEAD_DOT_X = 208;
	private static final int CREATIVE_LEFT_HEAD_DOT_Y = 8;
	private static final int CREATIVE_RIGHT_HEAD_DOT_X = 227;
	private static final int CREATIVE_RIGHT_HEAD_DOT_Y = 8;
	private static final int CREATIVE_BACK_DOT_X = 209;
	private static final int CREATIVE_BACK_DOT_Y = 25;

	private static final long ANIMATION_DURATION_NANOS = 320_000_000L;
	private static final long EFFECTS_SLIDE_DURATION_NANOS = 360_000_000L;

	private static boolean expanded = false;
	private static int leftHeadMode = 0; // 0 = glasses, 1 = mask
	private static int rightHeadMode = 0; // 0 = hat, 1 = ears
	private static int backMode = 0; // 0 = necklace, 1 = wings, 2 = cape

	private static float animationProgress = 0.0F;
	private static long lastFrameNanos = 0L;

	private static float effectsSlideProgress = 0.0F;
	private static long lastEffectsFrameNanos = 0L;
	private static WeakReference<Screen> lastEffectsScreen = new WeakReference<>(null);

	private static boolean togglePressed = false;
	private static boolean leftHeadDotPressed = false;
	private static boolean rightHeadDotPressed = false;
	private static boolean backDotPressed = false;

	private ExpandableInventoryController() {
	}

	public static boolean isCosmeticSlotActiveOnClient(final CosmeticSlotType type) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui == null) {
			return false;
		}
		Screen currentScreen = mc.gui.screen();
		boolean supportedScreen = currentScreen instanceof InventoryScreen
			|| (currentScreen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen());
		if (!supportedScreen || animationProgress < 0.999F) {
			return false;
		}
		return switch (type) {
			case GLASSES -> leftHeadMode == 0;
			case MASK -> leftHeadMode == 1;
			case HAT -> rightHeadMode == 0;
			case EARS -> rightHeadMode == 1;
		};
	}

	public static int getCraftingOffsetX() {
		return Math.round(CRAFTING_SHIFT_PX * easedProgress());
	}

	public static int adjustSlotX(final AbstractContainerScreen<?> screen, final @Nullable Slot slot, final int originalX) {
		if (slot == null) {
			return originalX;
		}
		if (screen instanceof InventoryScreen && slot.index >= 1 && slot.index <= 4) {
			return originalX + getCraftingOffsetX();
		}
		if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			CosmeticSlotType creativeCosmetic = resolveCreativeCosmeticSlot(slot);
			if (creativeCosmetic == CosmeticSlotType.GLASSES || creativeCosmetic == CosmeticSlotType.MASK) {
				return CREATIVE_LEFT_HEAD_X;
			}
			if (creativeCosmetic == CosmeticSlotType.HAT || creativeCosmetic == CosmeticSlotType.EARS) {
				return CREATIVE_RIGHT_HEAD_X;
			}
		}
		return originalX;
	}

	public static int adjustSlotY(final AbstractContainerScreen<?> screen, final @Nullable Slot slot, final int originalY) {
		if (slot == null) {
			return originalY;
		}
		if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			if (resolveCreativeCosmeticSlot(slot) != null) {
				return CREATIVE_TOP_ROW_Y;
			}
		}
		return originalY;
	}

	/**
	 * Creative's Survival-Inventory tab wraps InventoryMenu slots in {@code SlotWrapper} via {@code slots.add(slot)},
	 * leaving {@code slot.index == 0} and storing the InventoryMenu slot index in {@code slot.getContainerSlot()}.
	 */
	private static @Nullable CosmeticSlotType resolveCreativeCosmeticSlot(final Slot slot) {
		if (!(slot.container instanceof CosmeticEquipmentContainer)) {
			return null;
		}
		int containerSlot = slot.getContainerSlot();
		for (CosmeticSlotType type : CosmeticSlotType.values()) {
			if (containerSlot == type.menuSlotIndex() || containerSlot == type.containerIndex()) {
				return type;
			}
		}
		return null;
	}

	public static @Nullable Identifier filterNoItemIcon(
		final AbstractContainerScreen<?> screen,
		final Slot slot,
		final @Nullable Identifier original
	) {
		// Suppress vanilla empty offhand shield sprite since invnoexp/exp0..5 already draw the hand icon in slot 45.
		if (screen instanceof InventoryScreen && slot != null && slot.index == InventoryMenu.SHIELD_SLOT) {
			return null;
		}
		return original;
	}

	public static void renderBackground(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu menu
	) {
		updateAnimation();
		float eased = easedProgress();
		int shiftX = Math.round(CRAFTING_SHIFT_PX * eased);
		Identifier activeExpandedTex = TEX_EXPANDED[leftHeadMode * 6 + rightHeadMode * 3 + backMode];

		if (animationProgress <= 0.001F) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEX_COLLAPSED, xo, yo, 0.0F, 0.0F, GUI_WIDTH, GUI_HEIGHT, 256, 256);
		} else if (animationProgress >= 0.999F) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, activeExpandedTex, xo, yo, EXP_U_OFFSET, 0.0F, GUI_WIDTH, GUI_HEIGHT, 256, 256);
		} else {
			// Base frame + clear upper-right work area to composite sliding grid and bottom-to-top panel rollout.
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEX_COLLAPSED, xo, yo, 0.0F, 0.0F, GUI_WIDTH, GUI_HEIGHT, 256, 256);
			graphics.fill(xo + 76, yo + 7, xo + 172, yo + 79, PANEL_BG_COLOR);

			// Sliding 2x2 crafting grid
			int gridX = 97 + shiftX;
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEX_COLLAPSED, xo + gridX, yo + 17, 97.0F, 17.0F, 36, 36, 256, 256);

			// Arrow clipped cleanly as crafting grid slides toward the result slot
			int arrowVisibleWidth = Math.max(0, 153 - (gridX + 36));
			if (arrowVisibleWidth > 0) {
				graphics.blit(RenderPipelines.GUI_TEXTURED, TEX_COLLAPSED, xo + gridX + 36, yo + 27, 133.0F, 27.0F, arrowVisibleWidth, 17, 256, 256);
			}

			// Result slot stays fixed at (153, 27)
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEX_COLLAPSED, xo + 153, yo + 27, 153.0F, 27.0F, 18, 18, 256, 256);

			// Extra 2-column accessory panel rolls upward from the bottom edge (y = 79)
			int revealHeight = 18 + Math.round(54.0F * eased);
			int topV = 79 - revealHeight;
			graphics.blit(RenderPipelines.GUI_TEXTURED, activeExpandedTex, xo + 76, yo + topV, 76.0F + EXP_U_OFFSET, (float) topV, 38, revealHeight, 256, 256);
		}

		// Hide baked-in slot background silhouettes whenever an item occupies the corresponding slot.
		if (hasSlotItem(menu, InventoryMenu.SHIELD_SLOT)) {
			graphics.fill(xo + 77, yo + 62, xo + 77 + 16, yo + 62 + 16, SLOT_BG_COLOR);
		}
		if (animationProgress >= 0.999F) {
			hideOccupiedCosmeticSilhouettes(graphics, xo + CosmeticSlotType.GLASSES.slotX(), yo + CosmeticSlotType.GLASSES.slotY(), xo + CosmeticSlotType.HAT.slotX(), yo + CosmeticSlotType.HAT.slotY(), menu);
		}

		// Render interactive +/- toggle button over clean panel background so hover/pressed states stay crisp
		int btnX = xo + TOGGLE_BTN_BASE_X + shiftX;
		int btnY = yo + TOGGLE_BTN_Y;
		graphics.fill(btnX, btnY, btnX + TOGGLE_BTN_SIZE, btnY + TOGGLE_BTN_SIZE, PANEL_BG_COLOR);
		boolean hoverToggle = isPointInToggle(xo, yo, mouseX, mouseY);
		Identifier toggleTex = selectToggleTexture(expanded, hoverToggle, togglePressed);
		graphics.blit(RenderPipelines.GUI_TEXTURED, toggleTex, btnX, btnY, 0.0F, 0.0F, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, 16, 16);

		if (animationProgress >= 0.999F) {
			renderStubSlotHover(graphics, xo, yo, mouseX, mouseY, false);
		}
	}

	/**
	 * Renders the +/- toggle button and smooth bottom-to-top animated side drawer on Creative's Survival Inventory tab.
	 */
	public static void renderCreativeBackground(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu playerInventoryMenu
	) {
		updateAnimation();
		float eased = easedProgress();
		Identifier activeExpandedTex = TEX_EXPANDED[leftHeadMode * 6 + rightHeadMode * 3 + backMode];

		// Toggle button inside the Creative inventory tab, symmetrical to the offhand slot on the left.
		int btnX = xo + CREATIVE_TOGGLE_X;
		int btnY = yo + CREATIVE_TOGGLE_Y;
		boolean hoverToggle = isPointInRect(btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, mouseX, mouseY);
		Identifier toggleTex = selectToggleTexture(expanded, hoverToggle, togglePressed);
		graphics.blit(RenderPipelines.GUI_TEXTURED, toggleTex, btnX, btnY, 0.0F, 0.0F, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, 16, 16);

		if (animationProgress <= 0.001F) {
			return;
		}

		// Roll out vanilla-styled side panel smoothly upward from its bottom edge (yo + CREATIVE_PANEL_Y + CREATIVE_PANEL_H).
		int bottomY = yo + CREATIVE_PANEL_Y + CREATIVE_PANEL_H;
		int currentHeight = Math.max(10, Math.round(CREATIVE_PANEL_H * eased));
		int topY = bottomY - currentHeight;
		int panelX = xo + CREATIVE_PANEL_X;
		drawRightDockedPanelFrame(graphics, panelX, topY, CREATIVE_PANEL_W, currentHeight);

		// Composite the 2-column accessory art from exp0..5.png (u=78..116, v=7..79) rolling upward inside the frame.
		int revealHeight = Math.min(72, Math.max(0, currentHeight - 10));
		if (revealHeight > 0) {
			int slotsBottomY = yo + CREATIVE_SLOTS_ORIGIN_Y + 72;
			int destTopY = slotsBottomY - revealHeight;
			int srcTopV = 79 - revealHeight;
			graphics.blit(
				RenderPipelines.GUI_TEXTURED,
				activeExpandedTex,
				xo + CREATIVE_SLOTS_ORIGIN_X,
				destTopY,
				76.0F + EXP_U_OFFSET,
				(float) srcTopV,
				38,
				revealHeight,
				256,
				256
			);

			// Mask out the bottom-left offhand cell (y = 63..81) since Creative already has an offhand slot at (35, 20).
			int offhandCellTop = Math.max(destTopY, yo + CREATIVE_SLOTS_ORIGIN_Y + 54);
			if (offhandCellTop < slotsBottomY) {
				graphics.fill(xo + CREATIVE_SLOTS_ORIGIN_X, offhandCellTop, xo + CREATIVE_SLOTS_ORIGIN_X + 18, slotsBottomY, PANEL_BG_COLOR);
			}
		}

		if (animationProgress >= 0.999F) {
			hideOccupiedCosmeticSilhouettes(
				graphics,
				xo + CREATIVE_LEFT_HEAD_X,
				yo + CREATIVE_TOP_ROW_Y,
				xo + CREATIVE_RIGHT_HEAD_X,
				yo + CREATIVE_TOP_ROW_Y,
				playerInventoryMenu
			);
			renderStubSlotHover(graphics, xo, yo, mouseX, mouseY, true);
		}
	}

	/**
	 * Renders the small mode-switch dot buttons above slots (but below dragged cursor item and tooltips).
	 */
	public static void renderForegroundButtons(
		final AbstractContainerScreen<?> screen,
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY
	) {
		if (animationProgress < 0.999F) {
			return;
		}
		if (screen instanceof InventoryScreen) {
			renderSmallDot(graphics, xo + LEFT_HEAD_DOT_X, yo + LEFT_HEAD_DOT_Y, isPointInRect(xo + LEFT_HEAD_DOT_X, yo + LEFT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), leftHeadDotPressed);
			renderSmallDot(graphics, xo + RIGHT_HEAD_DOT_X, yo + RIGHT_HEAD_DOT_Y, isPointInRect(xo + RIGHT_HEAD_DOT_X, yo + RIGHT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), rightHeadDotPressed);
			renderSmallDot(graphics, xo + BACK_DOT_X, yo + BACK_DOT_Y, isPointInRect(xo + BACK_DOT_X, yo + BACK_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), backDotPressed);
		} else if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			renderSmallDot(graphics, xo + CREATIVE_LEFT_HEAD_DOT_X, yo + CREATIVE_LEFT_HEAD_DOT_Y, isPointInRect(xo + CREATIVE_LEFT_HEAD_DOT_X, yo + CREATIVE_LEFT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), leftHeadDotPressed);
			renderSmallDot(graphics, xo + CREATIVE_RIGHT_HEAD_DOT_X, yo + CREATIVE_RIGHT_HEAD_DOT_Y, isPointInRect(xo + CREATIVE_RIGHT_HEAD_DOT_X, yo + CREATIVE_RIGHT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), rightHeadDotPressed);
			renderSmallDot(graphics, xo + CREATIVE_BACK_DOT_X, yo + CREATIVE_BACK_DOT_Y, isPointInRect(xo + CREATIVE_BACK_DOT_X, yo + CREATIVE_BACK_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY), backDotPressed);
		}
	}

	public static void renderTooltips(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu menu
	) {
		renderTooltipsInternal(graphics, xo, yo, mouseX, mouseY, menu, menu.getCarried(), false);
	}

	public static void renderCreativeTooltips(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu playerInventoryMenu,
		final ItemStack carried
	) {
		renderTooltipsInternal(graphics, xo, yo, mouseX, mouseY, playerInventoryMenu, carried, true);
	}

	private static void renderTooltipsInternal(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu menu,
		final ItemStack carried,
		final boolean creative
	) {
		if (animationProgress < 0.999F) {
			return;
		}
		int leftHeadDotX = creative ? CREATIVE_LEFT_HEAD_DOT_X : LEFT_HEAD_DOT_X;
		int leftHeadDotY = creative ? CREATIVE_LEFT_HEAD_DOT_Y : LEFT_HEAD_DOT_Y;
		int rightHeadDotX = creative ? CREATIVE_RIGHT_HEAD_DOT_X : RIGHT_HEAD_DOT_X;
		int rightHeadDotY = creative ? CREATIVE_RIGHT_HEAD_DOT_Y : RIGHT_HEAD_DOT_Y;
		int backDotX = creative ? CREATIVE_BACK_DOT_X : BACK_DOT_X;
		int backDotY = creative ? CREATIVE_BACK_DOT_Y : BACK_DOT_Y;

		if (isPointInRect(xo + leftHeadDotX, yo + leftHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(
				Component.translatable(leftHeadMode == 0 ? "gui.ir.inventory.toggle_left_head_glasses" : "gui.ir.inventory.toggle_left_head_mask"),
				mouseX,
				mouseY
			);
			return;
		}
		if (isPointInRect(xo + rightHeadDotX, yo + rightHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(
				Component.translatable(rightHeadMode == 0 ? "gui.ir.inventory.toggle_right_head_hat" : "gui.ir.inventory.toggle_right_head_ears"),
				mouseX,
				mouseY
			);
			return;
		}
		if (isPointInRect(xo + backDotX, yo + backDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
			String key = switch (backMode) {
				case 1 -> "gui.ir.inventory.toggle_back_wings";
				case 2 -> "gui.ir.inventory.toggle_back_cape";
				default -> "gui.ir.inventory.toggle_back_necklace";
			};
			graphics.setTooltipForNextFrame(Component.translatable(key), mouseX, mouseY);
			return;
		}

		if (!carried.isEmpty()) {
			return;
		}

		Component slotTooltip = getHoveredSlotHintTooltip(xo, yo, mouseX, mouseY, menu, creative);
		if (slotTooltip != null) {
			graphics.setTooltipForNextFrame(slotTooltip, mouseX, mouseY);
		}
	}

	public static boolean isHoveringModeDot(
		final AbstractContainerScreen<?> screen,
		final int xo,
		final int yo,
		final double mouseX,
		final double mouseY
	) {
		if (animationProgress < 0.999F) {
			return false;
		}
		if (screen instanceof InventoryScreen) {
			return isPointInRect(xo + LEFT_HEAD_DOT_X, yo + LEFT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				|| isPointInRect(xo + RIGHT_HEAD_DOT_X, yo + RIGHT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				|| isPointInRect(xo + BACK_DOT_X, yo + BACK_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY);
		}
		if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			return isPointInRect(xo + CREATIVE_LEFT_HEAD_DOT_X, yo + CREATIVE_LEFT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				|| isPointInRect(xo + CREATIVE_RIGHT_HEAD_DOT_X, yo + CREATIVE_RIGHT_HEAD_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				|| isPointInRect(xo + CREATIVE_BACK_DOT_X, yo + CREATIVE_BACK_DOT_Y, DOT_SIZE, DOT_SIZE, mouseX, mouseY);
		}
		return false;
	}

	public static boolean isInsideCreativePanel(final int xo, final int yo, final double mouseX, final double mouseY) {
		if (animationProgress <= 0.001F) {
			return false;
		}
		return isPointInRect(xo + CREATIVE_PANEL_X, yo + CREATIVE_PANEL_Y, CREATIVE_PANEL_W, CREATIVE_PANEL_H, mouseX, mouseY);
	}

	public static boolean isExpanded() {
		return expanded;
	}

	public static boolean shouldShowEffectsOnLeft(final @Nullable AbstractContainerScreen<?> screen) {
		if (!expanded || !(screen instanceof ContainerScreenBounds bounds)) {
			return false;
		}
		if ((bounds.ir$getLeftPos() - 2) < 32) {
			return false;
		}
		if (screen instanceof CreativeModeInventoryScreen creative) {
			return creative.isInventoryOpen();
		}
		if (screen instanceof InventoryScreen inv) {
			return !(inv instanceof AbstractRecipeBookScreenAccessor accessor && accessor.ir$getRecipeBookComponent().isVisible());
		}
		return false;
	}

	public static float updateAndGetEffectsSlideProgress(final AbstractContainerScreen<?> screen) {
		if (!(screen instanceof InventoryScreen) && !(screen instanceof CreativeModeInventoryScreen)) {
			return 0.0F;
		}
		boolean targetLeft = shouldShowEffectsOnLeft(screen);
		long now = System.nanoTime();
		if (lastEffectsScreen.get() != screen) {
			lastEffectsScreen = new WeakReference<>(screen);
			lastEffectsFrameNanos = now;
			effectsSlideProgress = targetLeft ? 1.0F : 0.0F;
			return effectsSlideProgress;
		}
		long deltaNanos = Math.min(Math.max(0L, now - lastEffectsFrameNanos), 100_000_000L);
		lastEffectsFrameNanos = now;
		float step = (float) deltaNanos / (float) EFFECTS_SLIDE_DURATION_NANOS;
		if (targetLeft) {
			effectsSlideProgress = Math.min(1.0F, effectsSlideProgress + step);
		} else {
			effectsSlideProgress = Math.max(0.0F, effectsSlideProgress - step);
		}
		return effectsSlideProgress;
	}

	public static @Nullable Rect2i getLeftEffectsJeiArea(final AbstractContainerScreen<?> screen) {
		if (effectsSlideProgress < 0.5F || !(screen instanceof ContainerScreenBounds bounds)) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return null;
		}
		Collection<MobEffectInstance> activeEffects = mc.player.getActiveEffects();
		if (activeEffects.isEmpty()) {
			return null;
		}
		int leftEdge = bounds.ir$getLeftPos();
		int leftAvail = leftEdge - 2;
		if (leftAvail < 32) {
			return null;
		}
		int width = leftAvail >= 120 ? Math.min(120, leftAvail - 7) : 32;
		int spacing = activeEffects.size() > 5 ? 132 / (activeEffects.size() - 1) : 33;
		int height = (activeEffects.size() - 1) * spacing + 32;
		int x = Math.max(2, leftEdge - 2 - width);
		return new Rect2i(x, bounds.ir$getTopPos(), width, height);
	}

	public static List<Rect2i> getCreativeJeiExtraAreas(final CreativeModeInventoryScreen screen) {
		List<Rect2i> areas = new ArrayList<>();
		if (screen.isInventoryOpen() && (expanded || animationProgress > 0.001F) && screen instanceof ContainerScreenBounds bounds) {
			areas.add(new Rect2i(
				bounds.ir$getLeftPos() + CREATIVE_PANEL_X,
				bounds.ir$getTopPos() + CREATIVE_PANEL_Y,
				CREATIVE_PANEL_W,
				CREATIVE_PANEL_H
			));
		}
		Rect2i leftEffects = getLeftEffectsJeiArea(screen);
		if (leftEffects != null) {
			areas.add(leftEffects);
		}
		return areas;
	}

	public static List<Rect2i> getInventoryJeiExtraAreas(final InventoryScreen screen) {
		Rect2i leftEffects = getLeftEffectsJeiArea(screen);
		return leftEffects != null ? List.of(leftEffects) : List.of();
	}

	public static boolean mouseClicked(final int xo, final int yo, final double mouseX, final double mouseY, final int button) {
		return handleMouseClicked(xo, yo, mouseX, mouseY, button, false);
	}

	public static boolean mouseReleased(final int xo, final int yo, final double mouseX, final double mouseY, final int button) {
		return handleMouseReleased(xo, yo, mouseX, mouseY, button, false);
	}

	public static boolean creativeMouseClicked(final int xo, final int yo, final double mouseX, final double mouseY, final int button) {
		return handleMouseClicked(xo, yo, mouseX, mouseY, button, true);
	}

	public static boolean creativeMouseReleased(final int xo, final int yo, final double mouseX, final double mouseY, final int button) {
		return handleMouseReleased(xo, yo, mouseX, mouseY, button, true);
	}

	private static boolean handleMouseClicked(
		final int xo,
		final int yo,
		final double mouseX,
		final double mouseY,
		final int button,
		final boolean creative
	) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		boolean inToggle = creative
			? isPointInRect(xo + CREATIVE_TOGGLE_X, yo + CREATIVE_TOGGLE_Y, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, mouseX, mouseY)
			: isPointInToggle(xo, yo, mouseX, mouseY);
		if (inToggle) {
			togglePressed = true;
			return true;
		}
		if (animationProgress >= 0.999F) {
			int leftHeadDotX = creative ? CREATIVE_LEFT_HEAD_DOT_X : LEFT_HEAD_DOT_X;
			int leftHeadDotY = creative ? CREATIVE_LEFT_HEAD_DOT_Y : LEFT_HEAD_DOT_Y;
			int rightHeadDotX = creative ? CREATIVE_RIGHT_HEAD_DOT_X : RIGHT_HEAD_DOT_X;
			int rightHeadDotY = creative ? CREATIVE_RIGHT_HEAD_DOT_Y : RIGHT_HEAD_DOT_Y;
			int backDotX = creative ? CREATIVE_BACK_DOT_X : BACK_DOT_X;
			int backDotY = creative ? CREATIVE_BACK_DOT_Y : BACK_DOT_Y;
			if (isPointInRect(xo + leftHeadDotX, yo + leftHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				leftHeadDotPressed = true;
				return true;
			}
			if (isPointInRect(xo + rightHeadDotX, yo + rightHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				rightHeadDotPressed = true;
				return true;
			}
			if (isPointInRect(xo + backDotX, yo + backDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				backDotPressed = true;
				return true;
			}
		}
		return false;
	}

	public static void toggleExpanded() {
		expanded = !expanded;
		playClick();
	}

	private static boolean handleMouseReleased(
		final int xo,
		final int yo,
		final double mouseX,
		final double mouseY,
		final int button,
		final boolean creative
	) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		boolean handled = false;
		if (togglePressed) {
			togglePressed = false;
			boolean inToggle = creative
				? isPointInRect(xo + CREATIVE_TOGGLE_X, yo + CREATIVE_TOGGLE_Y, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, mouseX, mouseY)
				: isPointInToggle(xo, yo, mouseX, mouseY);
			if (inToggle) {
				expanded = !expanded;
				playClick();
			}
			handled = true;
		}
		int leftHeadDotX = creative ? CREATIVE_LEFT_HEAD_DOT_X : LEFT_HEAD_DOT_X;
		int leftHeadDotY = creative ? CREATIVE_LEFT_HEAD_DOT_Y : LEFT_HEAD_DOT_Y;
		int rightHeadDotX = creative ? CREATIVE_RIGHT_HEAD_DOT_X : RIGHT_HEAD_DOT_X;
		int rightHeadDotY = creative ? CREATIVE_RIGHT_HEAD_DOT_Y : RIGHT_HEAD_DOT_Y;
		int backDotX = creative ? CREATIVE_BACK_DOT_X : BACK_DOT_X;
		int backDotY = creative ? CREATIVE_BACK_DOT_Y : BACK_DOT_Y;
		if (leftHeadDotPressed) {
			leftHeadDotPressed = false;
			if (animationProgress >= 0.999F && isPointInRect(xo + leftHeadDotX, yo + leftHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				leftHeadMode = (leftHeadMode + 1) % 2;
				playClick();
			}
			handled = true;
		}
		if (rightHeadDotPressed) {
			rightHeadDotPressed = false;
			if (animationProgress >= 0.999F && isPointInRect(xo + rightHeadDotX, yo + rightHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				rightHeadMode = (rightHeadMode + 1) % 2;
				playClick();
			}
			handled = true;
		}
		if (backDotPressed) {
			backDotPressed = false;
			if (animationProgress >= 0.999F && isPointInRect(xo + backDotX, yo + backDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				backMode = (backMode + 1) % 3;
				playClick();
			}
			handled = true;
		}
		return handled;
	}

	private static void hideOccupiedCosmeticSilhouettes(
		final GuiGraphicsExtractor graphics,
		final int leftHeadX,
		final int leftHeadY,
		final int rightHeadX,
		final int rightHeadY,
		final InventoryMenu menu
	) {
		CosmeticSlotType activeLeftSlot = leftHeadMode == 0 ? CosmeticSlotType.GLASSES : CosmeticSlotType.MASK;
		if (hasSlotItem(menu, activeLeftSlot.menuSlotIndex())) {
			graphics.fill(leftHeadX, leftHeadY, leftHeadX + 16, leftHeadY + 16, SLOT_BG_COLOR);
		}
		CosmeticSlotType activeRightSlot = rightHeadMode == 0 ? CosmeticSlotType.HAT : CosmeticSlotType.EARS;
		if (hasSlotItem(menu, activeRightSlot.menuSlotIndex())) {
			graphics.fill(rightHeadX, rightHeadY, rightHeadX + 16, rightHeadY + 16, SLOT_BG_COLOR);
		}
	}

	private static void drawRightDockedPanelFrame(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final int width,
		final int height
	) {
		int x2 = x + width;
		int y2 = y + height;
		// Main gray interior (left edge blends seamlessly into the Creative inventory panel).
		graphics.fill(x, y + 1, x2 - 1, y2 - 1, PANEL_BG_COLOR);
		// Outer black border on top, right, bottom.
		graphics.fill(x + 2, y, x2 - 1, y + 1, BORDER_BLACK);
		graphics.fill(x2 - 1, y + 1, x2, y2 - 1, BORDER_BLACK);
		graphics.fill(x + 2, y2 - 1, x2 - 1, y2, BORDER_BLACK);
		// Inner light bevel along top edge.
		graphics.fill(x + 1, y + 1, x2 - 2, y + 3, BORDER_LIGHT);
		// Inner dark bevel along right and bottom edges.
		graphics.fill(x2 - 3, y + 2, x2 - 1, y2 - 1, BORDER_DARK);
		graphics.fill(x + 1, y2 - 3, x2 - 1, y2 - 1, BORDER_DARK);
	}

	private static boolean hasSlotItem(final InventoryMenu menu, final int slotIndex) {
		return slotIndex >= 0 && slotIndex < menu.slots.size() && menu.getSlot(slotIndex).hasItem();
	}

	private static void updateAnimation() {
		long now = System.nanoTime();
		if (lastFrameNanos == 0L) {
			lastFrameNanos = now;
			return;
		}
		long deltaNanos = Math.min(now - lastFrameNanos, 100_000_000L);
		lastFrameNanos = now;
		float step = (float) deltaNanos / (float) ANIMATION_DURATION_NANOS;
		if (expanded) {
			animationProgress = Math.min(1.0F, animationProgress + step);
		} else {
			animationProgress = Math.max(0.0F, animationProgress - step);
		}
	}

	private static float easedProgress() {
		float inv = 1.0F - animationProgress;
		return 1.0F - inv * inv * inv;
	}

	private static Identifier selectToggleTexture(final boolean isExpanded, final boolean hovered, final boolean pressed) {
		if (isExpanded) {
			if (pressed) {
				return MINUS_PRESSED;
			}
			return hovered ? MINUS_HOVER : MINUS_NORMAL;
		}
		if (pressed) {
			return PLUS_PRESSED;
		}
		return hovered ? PLUS_HOVER : PLUS_NORMAL;
	}

	private static void renderSmallDot(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final boolean hovered,
		final boolean pressed
	) {
		float u;
		float v;
		if (pressed) {
			u = 0.0F;
			v = 7.0F;
		} else if (hovered) {
			u = 7.0F;
			v = 0.0F;
		} else {
			u = 0.0F;
			v = 0.0F;
		}
		graphics.blit(RenderPipelines.GUI_TEXTURED, SMALL_DOTS, x, y, u, v, DOT_SIZE, DOT_SIZE, 15, 15);
	}

	private static void renderStubSlotHover(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final boolean creative
	) {
		int col0 = creative ? CREATIVE_LEFT_HEAD_X : 77;
		int col1 = creative ? CREATIVE_RIGHT_HEAD_X : 96;
		int row0 = creative ? CREATIVE_TOP_ROW_Y : 8;
		int leftHeadDotX = creative ? CREATIVE_LEFT_HEAD_DOT_X : LEFT_HEAD_DOT_X;
		int leftHeadDotY = creative ? CREATIVE_LEFT_HEAD_DOT_Y : LEFT_HEAD_DOT_Y;
		int rightHeadDotX = creative ? CREATIVE_RIGHT_HEAD_DOT_X : RIGHT_HEAD_DOT_X;
		int rightHeadDotY = creative ? CREATIVE_RIGHT_HEAD_DOT_Y : RIGHT_HEAD_DOT_Y;
		int backDotX = creative ? CREATIVE_BACK_DOT_X : BACK_DOT_X;
		int backDotY = creative ? CREATIVE_BACK_DOT_Y : BACK_DOT_Y;

		int[][] stubSlots = {
			{col0, row0 + 18}, {col0, row0 + 36},
			{col1, row0 + 18}, {col1, row0 + 36}, {col1, row0 + 54}
		};
		for (int[] slot : stubSlots) {
			int sx = xo + slot[0];
			int sy = yo + slot[1];
			if (isPointInRect(sx, sy, 16, 16, mouseX, mouseY)
				&& !isPointInRect(xo + leftHeadDotX, yo + leftHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				&& !isPointInRect(xo + rightHeadDotX, yo + rightHeadDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)
				&& !isPointInRect(xo + backDotX, yo + backDotY, DOT_SIZE, DOT_SIZE, mouseX, mouseY)) {
				graphics.fill(sx, sy, sx + 16, sy + 16, SLOT_HOVER_COLOR);
				return;
			}
		}
	}

	private static @Nullable Component getHoveredSlotHintTooltip(
		final int xo,
		final int yo,
		final int mouseX,
		final int mouseY,
		final InventoryMenu menu,
		final boolean creative
	) {
		int col0 = creative ? CREATIVE_LEFT_HEAD_X : 77;
		int col1 = creative ? CREATIVE_RIGHT_HEAD_X : 96;
		int row0 = creative ? CREATIVE_TOP_ROW_Y : 8;

		if (isPointInRect(xo + col0, yo + row0, 16, 16, mouseX, mouseY)) {
			CosmeticSlotType activeLeft = leftHeadMode == 0 ? CosmeticSlotType.GLASSES : CosmeticSlotType.MASK;
			if (hasSlotItem(menu, activeLeft.menuSlotIndex())) {
				return null;
			}
			return Component.translatable(leftHeadMode == 0 ? "gui.ir.inventory.slot.glasses" : "gui.ir.inventory.slot.mask");
		}
		if (isPointInRect(xo + col1, yo + row0, 16, 16, mouseX, mouseY)) {
			CosmeticSlotType activeRight = rightHeadMode == 0 ? CosmeticSlotType.HAT : CosmeticSlotType.EARS;
			if (hasSlotItem(menu, activeRight.menuSlotIndex())) {
				return null;
			}
			return Component.translatable(rightHeadMode == 0 ? "gui.ir.inventory.slot.hat" : "gui.ir.inventory.slot.ears");
		}
		if (isPointInRect(xo + col0, yo + row0 + 18, 16, 16, mouseX, mouseY)) {
			String key = switch (backMode) {
				case 1 -> "gui.ir.inventory.slot.wings";
				case 2 -> "gui.ir.inventory.slot.cape";
				default -> "gui.ir.inventory.slot.necklace";
			};
			return Component.translatable(key);
		}
		if (isPointInRect(xo + col0, yo + row0 + 36, 16, 16, mouseX, mouseY)) {
			return Component.translatable("gui.ir.inventory.slot.belt");
		}
		if (isPointInRect(xo + col1, yo + row0 + 18, 16, 16, mouseX, mouseY)) {
			return Component.translatable("gui.ir.inventory.slot.cosmetic_chest");
		}
		if (isPointInRect(xo + col1, yo + row0 + 36, 16, 16, mouseX, mouseY)) {
			return Component.translatable("gui.ir.inventory.slot.cosmetic_legs");
		}
		if (isPointInRect(xo + col1, yo + row0 + 54, 16, 16, mouseX, mouseY)) {
			return Component.translatable("gui.ir.inventory.slot.cosmetic_boots");
		}
		return null;
	}

	private static boolean isPointInToggle(final int xo, final int yo, final double mouseX, final double mouseY) {
		int btnX = xo + TOGGLE_BTN_BASE_X + getCraftingOffsetX();
		int btnY = yo + TOGGLE_BTN_Y;
		return isPointInRect(btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, mouseX, mouseY);
	}

	private static boolean isPointInRect(final int x, final int y, final int w, final int h, final double mouseX, final double mouseY) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	private static void playClick() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}
}
