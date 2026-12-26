package com.felgyle.ir.client.holddrop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class LitGlow {
	public static final int WHITE = OverlayTexture.pack(OverlayTexture.u(1.0F), 10);
	static boolean first;
	private static boolean thirdNow;

	private LitGlow() {
	}

	static void firstPerson(
		final LivingEntity entity,
		final ItemStack stack,
		final ItemDisplayContext context,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light
	) {
		ItemStackRenderState state = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(state, stack, context, entity);
		state.submit(pose, queue, light, WHITE, 0);
	}

	static boolean gameHand(
		final ItemStack stack,
		final PoseStack pose,
		final SubmitNodeCollector buffers,
		final int light,
		final float equip,
		final float partial
	) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && !stack.isEmpty() && stack.is(Items.TNT) && !Hands.figureSeen() && ThrowPose.litWhite(player.getId())) {
			boolean right = player.getMainArm() == HumanoidArm.RIGHT;
			float i = right ? 1.0F : -1.0F;
			SwingDescription now = player.getCurrentSwing();
			float swing = now != null && now.hand() == InteractionHand.MAIN_HAND ? player.getSwingAnimation(partial) : 0.0F;
			float root = (float) Math.sqrt(swing);
			float pi = (float) Math.PI;
			pose.pushPose();
			pose.translate(i * -0.4F * (float) Math.sin(root * pi), 0.2F * (float) Math.sin(root * pi * 2.0F), -0.2F * (float) Math.sin(swing * pi));
			pose.translate(i * 0.56F, -0.52F + equip * -0.6F, -0.72F);
			float f = (float) Math.sin(swing * swing * pi);
			float g = (float) Math.sin(root * pi);
			pose.rotate(Axis.YP.rotationDegrees(i * (45.0F + f * -20.0F)));
			pose.rotate(Axis.ZP.rotationDegrees(i * g * -20.0F));
			pose.rotate(Axis.XP.rotationDegrees(g * -80.0F));
			pose.rotate(Axis.YP.rotationDegrees(i * -45.0F));
			firstPerson(player, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, pose, buffers, light);
			pose.popPose();
			return true;
		}
		return false;
	}

	public static void third(final ArmedEntityRenderState state, final ItemStack stack, final HumanoidArm arm) {
		thirdNow = false;
		Minecraft mc = Minecraft.getInstance();
		if (state instanceof AvatarRenderState avatar
			&& stack != null
			&& stack.is(Items.TNT)
			&& mc.level != null
			&& mc.level.getEntity(avatar.id) instanceof LivingEntity entity) {
			thirdNow = arm == entity.getMainArm() && ThrowPose.litWhite(entity.getId());
		}
	}

	public static int overlay(final int overlay) {
		boolean white = thirdNow;
		thirdNow = false;
		return white ? WHITE : overlay;
	}
}
