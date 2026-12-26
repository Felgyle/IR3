package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.Grip;
import com.felgyle.ir.holddrop.View;
import com.felgyle.ir.holddrop.mc.Throwing;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ThrownWeaponRenderer extends EntityRenderer<ThrownWeapon, ThrownWeaponRenderer.State> {
	private final ItemModelResolver items;

	public ThrownWeaponRenderer(final Context context) {
		super(context);
		this.items = context.getItemModelResolver();
		this.shadowRadius = 0.15F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final ThrownWeapon weapon, final State state, final float partial) {
		super.extractRenderState(weapon, state, partial);
		ItemStack stack = weapon.getItem();
		if (stack.isEmpty()) {
			state.item.clear();
		} else {
			this.items.updateForNonLiving(state.item, stack, ItemDisplayContext.NONE, weapon);
		}
		state.yaw = Mth.lerp(partial, weapon.yRotO, weapon.getYRot());
		state.pitch = Mth.lerp(partial, weapon.xRotO, weapon.getXRot());
		state.stuck = weapon.isStuck();
		state.shake = weapon.shakeTime - partial;
		state.spin = (weapon.tickCount + partial) * (stack.isEmpty() ? 45.0F : spin(stack));
		state.longWeapon = weapon.isLong();
		state.pointLeft = !stack.isEmpty() && Throwing.pointLeft(stack);
	}

	private static float spin(final ItemStack stack) {
		return Grip.spin(Throwing.idOf(stack), () -> Throwing.kindKey(stack, View::list), () -> Throwing.heavy(stack, View::list));
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector queue, final CameraRenderState camera) {
		if (!state.item.isEmpty()) {
			pose.pushPose();
			pose.rotate(Axis.YP.rotationDegrees(state.yaw - 90.0F));
			pose.rotate(Axis.ZP.rotationDegrees(state.pitch));
			if (state.stuck) {
				pose.translate(-0.3, 0.0, 0.0);
				if (state.shake > 0.0F) {
					float size = state.longWeapon ? 0.36F : 1.0F;
					pose.rotate(Axis.ZP.rotationDegrees(-Mth.sin(state.shake * 3.0F) * state.shake * size));
				}
			} else if (!state.longWeapon) {
				pose.rotate(Axis.ZP.rotationDegrees(-state.spin));
			}
			pose.rotate(Axis.ZP.rotationDegrees(state.pointLeft ? -135.0F : -45.0F));
			pose.scale(0.9F, 0.9F, 0.9F);
			state.item.submit(pose, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
			super.submit(state, pose, queue, camera);
		}
	}

	public static class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw;
		float pitch;
		boolean stuck;
		float shake;
		float spin;
		boolean longWeapon;
		boolean pointLeft;
	}
}
