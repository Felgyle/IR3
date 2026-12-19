package com.okoro4ok.ir.client.gui;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.inventory.CrucibleMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Client container screen for the Crucible using the artist's 176x188 layout and 3-phase bubble strips:
 * start (42 frames) -> boiling loop (80 frames) -> fade-out (30 frames).
 */
public class CrucibleScreen extends AbstractContainerScreen<CrucibleMenu> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/gui/container/crucible.png");
	private static final Identifier BUBBLES_START_TEXTURE = IndustrialReNew.id("textures/gui/container/crucible_bubbles_start.png");
	private static final Identifier BUBBLES_LOOP_TEXTURE = IndustrialReNew.id("textures/gui/container/crucible_bubbles.png");
	private static final Identifier BUBBLES_FADE_TEXTURE = IndustrialReNew.id("textures/gui/container/crucible_bubbles_fade.png");
	private static final int GUI_WIDTH = 176;
	private static final int GUI_HEIGHT = 188;
	private static final int SLOT_BG_COLOR = 0xFF8B8B8B;

	// Exact bubble overlay coordinates (53, 51) and strip frame counts (50 ms/frame = 20 FPS)
	private static final int BUBBLE_X = 53;
	private static final int BUBBLE_Y = 51;
	private static final int BUBBLE_W = 64;
	private static final int BUBBLE_H = 48;
	private static final int BUBBLE_START_FRAMES = 42;
	private static final int BUBBLE_LOOP_FRAMES = 80;
	private static final int BUBBLE_FADE_FRAMES = 30;
	private static final long BUBBLE_FRAME_MS = 50L;
	private static final long SMELT_IDLE_GRACE_MS = 200L;

	// Exact pixel coordinates of the 4 droplet progress indicators: {dstX, dstY, srcU, srcV, width, height}
	private static final int[][] DROPLETS = {
		{42, 33, 181, 33, 12, 12},
		{67, 30, 204, 30, 7, 13},
		{94, 30, 225, 30, 7, 13},
		{113, 33, 242, 33, 12, 12}
	};

	private enum BubblePhase {
		IDLE,
		STARTING,
		LOOPING,
		FADING
	}

	private BubblePhase bubblePhase = BubblePhase.IDLE;
	private long phaseStartMs = 0L;
	private long lastActiveSmeltMs = -1L;

	public CrucibleScreen(final CrucibleMenu menu, final Inventory playerInventory, final Component title) {
		super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int xo = this.leftPos;
		int yo = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

		// Hide baked-in slot ghost icons (ingot / ingot / plate / dust) whenever an input slot is occupied.
		for (int i = 0; i < CrucibleMenu.INPUT_SLOT_COUNT; i++) {
			if (this.menu.hasInput(i)) {
				int sx = xo + CrucibleMenu.INPUT_SLOT_X[i];
				int sy = yo + CrucibleMenu.INPUT_SLOT_Y;
				graphics.fill(sx, sy, sx + 16, sy + 16, SLOT_BG_COLOR);
			}
		}

		long nowMs = System.currentTimeMillis();
		int progress = this.menu.getProgress();
		this.updateAndRenderBubbles(graphics, xo, yo, progress, nowMs);

		if (progress > 0) {
			int maxProgress = this.menu.getMaxProgress();
			float ratio = Math.min(1.0F, (float) progress / (float) maxProgress);
			for (int i = 0; i < DROPLETS.length; i++) {
				if (!this.menu.isDropletActive(i)) {
					continue;
				}
				int[] d = DROPLETS[i];
				int fillHeight = Math.round(d[5] * ratio);
				if (fillHeight > 0) {
					graphics.blit(
						RenderPipelines.GUI_TEXTURED,
						TEXTURE,
						xo + d[0],
						yo + d[1],
						(float) d[2],
						(float) d[3],
						d[4],
						fillHeight,
						256,
						256
					);
				}
			}
		}
	}

	private void updateAndRenderBubbles(
		final GuiGraphicsExtractor graphics,
		final int xo,
		final int yo,
		final int progress,
		final long nowMs
	) {
		if (progress > 0) {
			this.lastActiveSmeltMs = nowMs;
			if (this.bubblePhase == BubblePhase.IDLE || this.bubblePhase == BubblePhase.FADING) {
				if (progress > BUBBLE_START_FRAMES) {
					this.bubblePhase = BubblePhase.LOOPING;
					this.phaseStartMs = nowMs - (long) (progress - BUBBLE_START_FRAMES) * BUBBLE_FRAME_MS;
				} else {
					this.bubblePhase = BubblePhase.STARTING;
					this.phaseStartMs = nowMs - (long) Math.max(0, progress - 1) * BUBBLE_FRAME_MS;
				}
			}
		} else if ((this.bubblePhase == BubblePhase.STARTING || this.bubblePhase == BubblePhase.LOOPING)
			&& (this.lastActiveSmeltMs < 0L || nowMs - this.lastActiveSmeltMs > SMELT_IDLE_GRACE_MS)) {
			this.bubblePhase = BubblePhase.FADING;
			this.phaseStartMs = nowMs;
		}

		if (this.bubblePhase == BubblePhase.IDLE) {
			return;
		}

		long elapsedFrames = Math.max(0L, (nowMs - this.phaseStartMs) / BUBBLE_FRAME_MS);
		if (this.bubblePhase == BubblePhase.STARTING) {
			if (elapsedFrames >= BUBBLE_START_FRAMES) {
				this.bubblePhase = BubblePhase.LOOPING;
				this.phaseStartMs += BUBBLE_START_FRAMES * BUBBLE_FRAME_MS;
				elapsedFrames = Math.max(0L, (nowMs - this.phaseStartMs) / BUBBLE_FRAME_MS);
			} else {
				blitBubbleFrame(graphics, BUBBLES_START_TEXTURE, xo, yo, (int) elapsedFrames, BUBBLE_START_FRAMES);
				return;
			}
		}

		if (this.bubblePhase == BubblePhase.LOOPING) {
			int loopFrame = (int) (elapsedFrames % BUBBLE_LOOP_FRAMES);
			blitBubbleFrame(graphics, BUBBLES_LOOP_TEXTURE, xo, yo, loopFrame, BUBBLE_LOOP_FRAMES);
			return;
		}

		if (this.bubblePhase == BubblePhase.FADING) {
			if (elapsedFrames >= BUBBLE_FADE_FRAMES) {
				this.bubblePhase = BubblePhase.IDLE;
				return;
			}
			blitBubbleFrame(graphics, BUBBLES_FADE_TEXTURE, xo, yo, (int) elapsedFrames, BUBBLE_FADE_FRAMES);
		}
	}

	private static void blitBubbleFrame(
		final GuiGraphicsExtractor graphics,
		final Identifier texture,
		final int xo,
		final int yo,
		final int frameIndex,
		final int totalFrames
	) {
		graphics.blit(
			RenderPipelines.GUI_TEXTURED,
			texture,
			xo + BUBBLE_X,
			yo + BUBBLE_Y,
			0.0F,
			(float) (frameIndex * BUBBLE_H),
			BUBBLE_W,
			BUBBLE_H,
			BUBBLE_W,
			BUBBLE_H * totalFrames
		);
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int xm, final int ym) {
		// Custom GUI layout places top slots at y=11 and cauldron feet down to y=100; omit vanilla text labels to avoid overlap.
	}
}
