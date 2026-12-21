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
 * Authentic Envelope Mailbox screen using mailbox.png (308x170 on 512x256 sheet):
 * - Left panel: 18 inbox slots + mailbox address rename bar
 * - Top-right: Sun (Pigeon food), Moon (Courier Bat food), Outgoing Mail slot & Send button
 *   with detailed engraved food silhouettes (cycling when hovered with an empty cursor)
 * - Bottom-right: Player inventory
 */
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu> {
	private static final Identifier MAILBOX_TEX = IndustrialReNew.id("textures/gui/mailbox.png");
	private static final int GUI_WIDTH = 308;
	private static final int GUI_HEIGHT = 170;
	private static final long CYCLE_INTERVAL_MS = 850L;

	private static final int DAY_SLOT_X = 194;
	private static final int DAY_SLOT_Y = 21;
	private static final int NIGHT_SLOT_X = 194;
	private static final int NIGHT_SLOT_Y = 53;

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

	private EditBox addressBox;
	private long dayHoverStartMs = -1L;
	private long nightHoverStartMs = -1L;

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

		this.addressBox = new EditBox(this.font, xo + 12, yo + 140, 74, 15, Component.literal("Адрес"));
		this.addressBox.setMaxLength(32);
		this.addressBox.setValue(this.title.getString());
		this.addRenderableWidget(this.addressBox);

		this.addRenderableWidget(
			Button.builder(Component.literal("OK"), btn -> {
				String next = this.addressBox.getValue().trim();
				if (!next.isEmpty()) {
					ClientPlayNetworking.send(new MailNetworking.MailboxActionPayload(MailNetworking.MailboxActionPayload.ACTION_RENAME, next));
				}
			}).bounds(xo + 90, yo + 139, 28, 17).build()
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

	private static boolean isInsideSlot(final int mouseX, final int mouseY, final int slotX, final int slotY) {
		return mouseX >= slotX - 1 && mouseX < slotX + 17 && mouseY >= slotY - 1 && mouseY < slotY + 17;
	}

	private static void drawGhostIcon(final GuiGraphicsExtractor graphics, final Identifier tex, final int x, final int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, 16, 16, 16, 16);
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

		long now = System.currentTimeMillis();
		boolean emptyCursor = this.menu.getCarried().isEmpty();

		// Sun slot (daytime pigeon food): wheat seeds by default; cycles all seeds + bread when hovered with empty cursor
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

		// Moon slot (nighttime courier bat food): phantom eye by default; cycles phantom eye -> spider eye -> sweet berries -> glow berries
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
	}
}
