package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.HandClaim;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.mc.Loader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Hands {
	static boolean inside;
	private static Method armWithItem;
	private static boolean armLooked;
	private static boolean moveBroken;
	private static final Logger LOG = LoggerFactory.getLogger("IR-HoldDrop");

	private Hands() {
	}

	public static boolean hidesHeld(final int entity) {
		return false;
	}

	static boolean figureSeen() {
		return false;
	}

	public static boolean handsOn() {
		return Loader.firstHandsMode() != 2 && Minecraft.getInstance().gui.screen() == null;
	}

	private static boolean winding(final LocalPlayer player) {
		Settings settings = Loader.clientSettings();
		return player != null
			&& settings != null
			&& Loader.animates()
			&& handsOn()
			&& (ClientThrow.windingUp() && !player.getMainHandItem().isEmpty() || ClientThrow.afterShowing() || ClientThrow.litShowing())
			&& !HandClaim.takenByOther("hold_drop_to_throw_kkp");
	}

	static boolean drawsBack(final ItemStack stack) {
		Settings settings = Loader.clientSettings();
		return settings != null
			&& !settings.ownSpear()
			&& stack != null
			&& !stack.isEmpty()
			&& ClientThrow.longFlight(stack)
			&& !"NONE".equals(String.valueOf(stack.getUseAnimation()));
	}

	private static int pull(final float partial) {
		return Math.round(Mth.clamp(ClientThrow.charged(partial), 0.0F, 1.0F) * 10.0F);
	}

	public static boolean ownPass(
		final FirstPersonHandsAndItemsRenderer renderer,
		final float partial,
		final PoseStack pose,
		final SubmitNodeCollector buffers,
		final PlayerRenderState playerState,
		final FirstPersonHandsAndItemsRenderState state
	) {
		LocalPlayer player = Minecraft.getInstance().player;
		Settings settings = Loader.clientSettings();
		if (!inside
			&& renderer != null
			&& playerState != null
			&& state != null
			&& playerState.avatarRenderState != null
			&& settings != null
			&& winding(player)
			&& settings.ownHands()
			&& (!ClientThrow.windingUp() || !drawsBack(state.mainHandItem))) {
			int light = playerState.avatarRenderState.lightCoords;
			pose.pushPose();
			pose.rotate(Axis.XP.rotationDegrees((state.viewXRot - state.xBob) * 0.1F));
			pose.rotate(Axis.YP.rotationDegrees((state.viewYRot - state.yBob) * 0.1F));
			if (!ClientThrow.renderHand(InteractionHand.MAIN_HAND, state.mainHandItem, pose, buffers, light, 0.0F, partial)) {
				plain(player, state, InteractionHand.MAIN_HAND, state.mainHandItem, pose, buffers, light);
			}
			if (!ClientThrow.renderOffHand(player, pose, buffers, light, partial)) {
				plain(player, state, InteractionHand.OFF_HAND, state.offHandItem, pose, buffers, light);
			}
			pose.popPose();
			HandClaim.claim("hold_drop_to_throw_kkp");
			return true;
		}
		return false;
	}

	private static void plain(
		final LocalPlayer player,
		final FirstPersonHandsAndItemsRenderState state,
		final InteractionHand hand,
		final ItemStack stack,
		final PoseStack pose,
		final SubmitNodeCollector buffers,
		final int light
	) {
		if (stack != null && !stack.isEmpty()) {
			boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
			pose.pushPose();
			pose.translate((right ? 1.0F : -1.0F) * 0.56F, -0.52F, -0.72F);
			(hand == InteractionHand.MAIN_HAND ? state.mainHandRenderState : state.offHandRenderState)
				.submit(pose, buffers, light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}

	public static boolean renderMoved(
		final FirstPersonHandsAndItemsRenderer renderer,
		final Object[] args,
		final InteractionHand hand,
		final PoseStack pose,
		final float partial
	) {
		LocalPlayer me = Minecraft.getInstance().player;
		Settings settings = Loader.clientSettings();
		ItemStack stack = args != null && args.length > 6 && args[6] instanceof ItemStack s ? s : ItemStack.EMPTY;
		if (inside || moveBroken || renderer == null || settings == null || hand != InteractionHand.MAIN_HAND || stack.isEmpty() || !ClientThrow.windingUp() || !winding(me)) {
			return false;
		}
		if (drawsBack(stack)) {
			if (!drawnBack(renderer, me, args, hand, stack, pull(partial))) {
				return false;
			}
			if (settings.ownHands() && !me.isUsingItem() && args[9] instanceof SubmitNodeCollector queue && args[10] instanceof Integer light) {
				ClientThrow.armOnDrawnBack(me, pose, queue, light, partial);
			}
			HandClaim.claim("hold_drop_to_throw_kkp");
			return true;
		}
		if (settings.ownHands()) {
			return false;
		}
		Method draw = armWithItem();
		if (draw == null) {
			return false;
		}
		float side = me.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		float e = ClientThrow.eased(partial);
		pose.pushPose();
		pose.translate(side * 0.56F, -0.52F - 0.05F * e, -0.72F - 0.06F * e);
		pose.rotate(Axis.XP.rotationDegrees(18.0F * e));
		pose.translate(-side * 0.56F, 0.52F, 0.72F);
		inside = true;
		try {
			draw.invoke(renderer, args);
		} catch (Throwable err) {
			moveBroken = true;
			LOG.warn("Hold Drop Hands: could not invoke game hand wind-up", err);
		} finally {
			inside = false;
			pose.popPose();
		}
		HandClaim.claim("hold_drop_to_throw_kkp");
		return true;
	}

	private static boolean drawnBack(
		final FirstPersonHandsAndItemsRenderer renderer,
		final LocalPlayer player,
		final Object[] args,
		final InteractionHand hand,
		final ItemStack stack,
		final int used
	) {
		Method draw = !moveBroken && player != null ? armWithItem() : null;
		if (draw != null
			&& args[0] instanceof PlayerRenderState playerState
			&& args[1] instanceof FirstPersonHandsAndItemsRenderState state
			&& playerState.avatarRenderState != null) {
			AvatarRenderState avatar = playerState.avatarRenderState;
			boolean was = player.isUsingItem();
			boolean avatarUsing = avatar.isUsingItem;
			InteractionHand avatarHand = avatar.useItemHand;
			int remaining = state.useItemRemainingTicks;
			boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
			Object[] call = args.clone();
			call[5] = 0.0F;
			call[7] = 0.0F;
			inside = true;
			try {
				if (!was) {
					player.startUsingItem(hand);
				}
				avatar.isUsingItem = true;
				avatar.useItemHand = hand;
				state.useItemRemainingTicks = Math.max(1, player.getUseItemRemainingTicks() - used);
				Minecraft.getInstance()
					.getItemModelResolver()
					.updateForLiving(
						hand == InteractionHand.MAIN_HAND ? state.mainHandRenderState : state.offHandRenderState,
						stack,
						right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
						player
					);
				draw.invoke(renderer, call);
			} catch (Throwable err) {
				moveBroken = true;
				LOG.warn("Hold Drop Hands: could not draw drawn-back spear", err);
			} finally {
				avatar.isUsingItem = avatarUsing;
				avatar.useItemHand = avatarHand;
				state.useItemRemainingTicks = remaining;
				if (!was && player.isUsingItem()) {
					player.stopUsingItem();
				}
				inside = false;
			}
			return true;
		}
		return false;
	}

	private static Method armWithItem() {
		if (!armLooked) {
			armLooked = true;
			try {
				for (Method m : FirstPersonHandsAndItemsRenderer.class.getDeclaredMethods()) {
					Class<?>[] p = m.getParameterTypes();
					if (p.length == 11
						&& p[4] == InteractionHand.class
						&& p[6] == ItemStack.class
						&& p[8] == PoseStack.class
						&& p[9] == SubmitNodeCollector.class
						&& p[10] == int.class) {
						m.setAccessible(true);
						armWithItem = m;
						break;
					}
				}
			} catch (Throwable ignored) {
				armWithItem = null;
			}
		}
		return armWithItem;
	}
}
