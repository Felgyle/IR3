package com.felgyle.ir.client.gui;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailNetworking;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.inventory.MailboxMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Envelope Mailbox screen (308x170 on 512x256 sheet):
 * - Left panel: 18 inbox slots + bottom-left gray clock + mailbox address rename bar
 * - Top-right: 3 courier food slots (Pigeon, Bat, Snail) with crisp 4x-SSAA grayscale snapshot icons
 *   that animate on hover (pigeon & bat hop and fly; snail slowly crawls in place wiggling eyestalks!)
 * - Cycling sculpted food silhouettes inside each empty slot when hovered with an empty cursor
 * - Bottom-right: Player inventory
 */
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu> {
	private static final Identifier MAILBOX_TEX = IndustrialReNew.id("textures/gui/mailbox.png");
	private static final Identifier PIGEON_COURIER_TEX = IndustrialReNew.id("textures/gui/sprites/mailbox/courier/pigeon_bw.png");
	private static final Identifier BAT_COURIER_TEX = IndustrialReNew.id("textures/gui/sprites/mailbox/courier/bat_bw.png");
	private static final Identifier SNAIL_COURIER_TEX = IndustrialReNew.id("textures/gui/sprites/mailbox/courier/snail_bw.png");

	private static final int GUI_WIDTH = 308;
	private static final int GUI_HEIGHT = 170;
	private static final long CYCLE_INTERVAL_MS = 850L;

	private static final int DAY_SLOT_X = 194;
	private static final int DAY_SLOT_Y = 8;
	private static final int NIGHT_SLOT_X = 194;
	private static final int NIGHT_SLOT_Y = 31;
	private static final int SNAIL_SLOT_X = 194;
	private static final int SNAIL_SLOT_Y = 54;

	private static final int COURIER_ICON_X = 161;
	private static final int COURIER_ICON_SIZE = 26;
	private static final int COURIER_FRAME_PX = 78; // 3x native SSAA frame resolution -> razor-sharp!
	private static final int PIGEON_FRAMES = 36;
	private static final int BAT_FRAMES = 36;
	private static final int SNAIL_FRAMES = 16;
	private static final long FLY_FRAME_MS = 32L; // ~31 FPS silky smooth wingbeats!
	private static final long CRAWL_FRAME_MS = 115L;

	private static final Identifier[] DAY_GHOSTS = {
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/wheat_seeds.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/pumpkin_seeds.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/melon_seeds.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/beetroot_seeds.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/torchflower_seeds.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/pitcher_pod.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/wheat.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/bread.png")
	};

	private static final Identifier[] NIGHT_GHOSTS = {
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/phantom_eye.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/spider_eye.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/sweet_berries.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/glow_berries.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/cod.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/salmon.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/tropical_fish.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/pufferfish.png")
	};

	private static final Identifier[] SNAIL_GHOSTS = {
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/short_grass.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/fern.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/bush.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/moss_block.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/moss_carpet.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/carrot.png"),
		IndustrialReNew.id("textures/gui/sprites/mailbox/ghost/beetroot.png")
	};

	private EditBox addressBox;
	private long dayHoverStartMs = -1L;
	private long nightHoverStartMs = -1L;
	private long snailHoverStartMs = -1L;
	private long pigeonAnimStartMs = -1L;
	private long batAnimStartMs = -1L;
	private long snailAnimStartMs = -1L;

	public MailboxScreen(final MailboxMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
		this.titleLabelX = 10;
		this.titleLabelY = 6;
		this.inventoryLabelX = 140;
		this.inventoryLabelY = 77;
	}

	@Override
	protected void init() {
		super.init();
		int xo = this.leftPos;
		int yo = this.topPos;

		// Shifted right cleanly to make room for the gray Clock icon at (10, 140)
		this.addressBox = new EditBox(this.font, xo + 30, yo + 140, 58, 15, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setValue(this.title.getString());
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("OK"), btn -> {
				String next = this.addressBox.getValue().trim();
				if (!next.isEmpty()) {
					ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_RENAME, next));
				}
			}).bounds(xo + 92, yo + 139, 26, 17).build()
		);

		this.addRenderableWidget(
			Button.builder(Component.literal("Отправить"), btn ->
				ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_SEND, ""))
			).bounds(xo + 240, yo + 36, 64, 18).build()
		);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.addressBox != null && this.addressBox.isFocused()) {
			if (event.key() == 256) {
				this.addressBox.setFocused(false);
				return true;
			}
			return this.addressBox.keyPressed(event);
		}
		return super.keyPressed(event);
	}

	private static boolean isInsideRect(final int mouseX, final int mouseY, final int x, final int y, final int w, final int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	private static boolean isInsideSlot(final int mouseX, final int mouseY, final int slotX, final int slotY) {
		return isInsideRect(mouseX, mouseY, slotX - 1, slotY - 1, 18, 18);
	}

	private static void drawGhostIcon(final GuiGraphicsExtractor graphics, final Identifier tex, final int x, final int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, 16, 16, 16, 16);
	}

	private static void drawCourierFrame(
		final GuiGraphicsExtractor graphics,
		final Identifier stripTex,
		final int x,
		final int y,
		final int frameIndex,
		final int totalFrames
	) {
		int sheetH = COURIER_FRAME_PX * totalFrames;
		graphics.blit(
			RenderPipelines.GUI_TEXTURED,
			stripTex,
			x, y,
			0.0F, frameIndex * (float) COURIER_FRAME_PX,
			COURIER_ICON_SIZE, COURIER_ICON_SIZE,
			COURIER_FRAME_PX, COURIER_FRAME_PX,
			COURIER_FRAME_PX, sheetH
		);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;

		graphics.blit(RenderPipelines.GUI_TEXTURED, MAILBOX_TEX, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 512, 256);

		// Draw crisp slot backgrounds for the 18 inbox slots (6x3) inside the left inbox panel
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 6; col++) {
				int sx = xo + 13 + col * 18;
				int sy = yo + 25 + row * 18;
				graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
				graphics.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
				graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
			}
		}

		long now = System.nanoTime() / 1_000_000L;
		boolean emptyCursor = this.menu.getCarried().isEmpty();

		// Animated HD grayscale courier icons (trigger when hovering icon OR its food slot)
		int cx = xo + COURIER_ICON_X;
		boolean hoverPigeon = isInsideRect(mouseX, mouseY, cx, yo + 3, COURIER_ICON_SIZE, COURIER_ICON_SIZE)
			|| isInsideSlot(mouseX, mouseY, xo + DAY_SLOT_X, yo + DAY_SLOT_Y);
		int pFrame = 0;
		if (hoverPigeon) {
			if (this.pigeonAnimStartMs < 0L) {
				this.pigeonAnimStartMs = now;
			}
			pFrame = (int) (((now - this.pigeonAnimStartMs) / FLY_FRAME_MS) % PIGEON_FRAMES);
		} else {
			this.pigeonAnimStartMs = -1L;
		}
		drawCourierFrame(graphics, PIGEON_COURIER_TEX, cx, yo + 3, pFrame, PIGEON_FRAMES);

		boolean hoverBat = isInsideRect(mouseX, mouseY, cx, yo + 26, COURIER_ICON_SIZE, COURIER_ICON_SIZE)
			|| isInsideSlot(mouseX, mouseY, xo + NIGHT_SLOT_X, yo + NIGHT_SLOT_Y);
		int bFrame = 0;
		if (hoverBat) {
			if (this.batAnimStartMs < 0L) {
				this.batAnimStartMs = now;
			}
			bFrame = (int) (((now - this.batAnimStartMs) / FLY_FRAME_MS) % BAT_FRAMES);
		} else {
			this.batAnimStartMs = -1L;
		}
		drawCourierFrame(graphics, BAT_COURIER_TEX, cx, yo + 26, bFrame, BAT_FRAMES);

		boolean hoverSnail = isInsideRect(mouseX, mouseY, cx, yo + 49, COURIER_ICON_SIZE, COURIER_ICON_SIZE)
			|| isInsideSlot(mouseX, mouseY, xo + SNAIL_SLOT_X, yo + SNAIL_SLOT_Y);
		int sFrame = 0;
		if (hoverSnail) {
			if (this.snailAnimStartMs < 0L) {
				this.snailAnimStartMs = now;
			}
			sFrame = (int) (((now - this.snailAnimStartMs) / CRAWL_FRAME_MS) % SNAIL_FRAMES);
		} else {
			this.snailAnimStartMs = -1L;
		}
		drawCourierFrame(graphics, SNAIL_COURIER_TEX, cx, yo + 49, sFrame, SNAIL_FRAMES);

		// Pigeon food slot ghosts
		if (!this.menu.getSlot(MailboxBlockEntity.DAY_FOOD_SLOT).hasItem()) {
			int dx = xo + DAY_SLOT_X;
			int dy = yo + DAY_SLOT_Y;
			if (emptyCursor && isInsideSlot(mouseX, mouseY, dx, dy)) {
				if (this.dayHoverStartMs < 0L) {
					this.dayHoverStartMs = now;
				}
				int idx = (int) (((now - this.dayHoverStartMs) / CYCLE_INTERVAL_MS) % DAY_GHOSTS.length);
				drawGhostIcon(graphics, DAY_GHOSTS[idx], dx, dy);
			} else {
				this.dayHoverStartMs = -1L;
				drawGhostIcon(graphics, DAY_GHOSTS[0], dx, dy);
			}
		} else {
			this.dayHoverStartMs = -1L;
		}

		// Bat food slot ghosts
		if (!this.menu.getSlot(MailboxBlockEntity.NIGHT_FOOD_SLOT).hasItem()) {
			int nx = xo + NIGHT_SLOT_X;
			int ny = yo + NIGHT_SLOT_Y;
			if (emptyCursor && isInsideSlot(mouseX, mouseY, nx, ny)) {
				if (this.nightHoverStartMs < 0L) {
					this.nightHoverStartMs = now;
				}
				int idx = (int) (((now - this.nightHoverStartMs) / CYCLE_INTERVAL_MS) % NIGHT_GHOSTS.length);
				drawGhostIcon(graphics, NIGHT_GHOSTS[idx], nx, ny);
			} else {
				this.nightHoverStartMs = -1L;
				drawGhostIcon(graphics, NIGHT_GHOSTS[0], nx, ny);
			}
		} else {
			this.nightHoverStartMs = -1L;
		}

		// Snail food slot ghosts (grass, fern, bush, moss block, moss carpet, carrot, beetroot)
		if (!this.menu.getSlot(MailboxBlockEntity.SNAIL_FOOD_SLOT).hasItem()) {
			int sx = xo + SNAIL_SLOT_X;
			int sy = yo + SNAIL_SLOT_Y;
			if (emptyCursor && isInsideSlot(mouseX, mouseY, sx, sy)) {
				if (this.snailHoverStartMs < 0L) {
					this.snailHoverStartMs = now;
				}
				int idx = (int) (((now - this.snailHoverStartMs) / CYCLE_INTERVAL_MS) % SNAIL_GHOSTS.length);
				drawGhostIcon(graphics, SNAIL_GHOSTS[idx], sx, sy);
			} else {
				this.snailHoverStartMs = -1L;
				drawGhostIcon(graphics, SNAIL_GHOSTS[0], sx, sy);
			}
		} else {
			this.snailHoverStartMs = -1L;
		}
	}
}
