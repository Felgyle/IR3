package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.mc.Throwing;
import com.felgyle.ir.holddrop.mc.ThrownThing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.LeashState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

public class ThrownThingRenderer extends EntityRenderer<ThrownThing, ThrownThingRenderer.State> {
	private final ItemModelResolver items;
	private static final int BRICK_LAYERS = 5;
	private static final float BRICK_GAP = 0.05625F;
	private static final float BRICK_SCALE = 0.45F;
	private static final float BRICK_TUMBLE = 18.0F;
	private static final float BRICK_ROLL = 7.0F;

	public ThrownThingRenderer(final Context context) {
		super(context);
		this.items = context.getItemModelResolver();
		this.shadowRadius = 0.15F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final ThrownThing thing, final State state, final float partial) {
		super.extractRenderState(thing, state, partial);
		ItemStack stack = thing.shown();
		Entity eye = Minecraft.getInstance().getCameraEntity();
		if (!stack.isEmpty() && (thing.tickCount >= 2 || eye == null || !(eye.distanceToSqr(thing) < 12.25))) {
			this.items.updateForNonLiving(state.item, stack, ItemDisplayContext.FIXED, thing);
		} else {
			state.item.clear();
		}
		state.yaw = Mth.lerp(partial, thing.yRotO, thing.getYRot());
		state.tumble = (thing.tickCount + partial) * -24.0F;
		state.age = thing.tickCount + partial;
		state.brick = !stack.isEmpty() && Throwing.kindOf(stack) == Throwing.Kind.BRICK;
		state.leashStates = rope(thing, partial);
	}

	private static List<LeashState> rope(final ThrownThing thing, final float partial) {
		Entity owner = thing.getOwner();
		if (thing.isLead() && owner != null && owner.level() == thing.level()) {
			LeashState rope = new LeashState();
			rope.offset = new Vec3(0.0, 0.15, 0.0);
			rope.start = thing.getPosition(partial).add(rope.offset);
			rope.end = owner.getRopeHoldPosition(partial);
			BlockPos from = BlockPos.containing(rope.start);
			BlockPos to = BlockPos.containing(rope.end);
			rope.startBlockLight = thing.level().getBrightness(LightLayer.BLOCK, from);
			rope.endBlockLight = thing.level().getBrightness(LightLayer.BLOCK, to);
			rope.startSkyLight = thing.level().getBrightness(LightLayer.SKY, from);
			rope.endSkyLight = thing.level().getBrightness(LightLayer.SKY, to);
			rope.slack = true;
			return List.of(rope);
		}
		return null;
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector queue, final CameraRenderState camera) {
		if (!state.item.isEmpty()) {
			pose.pushPose();
			pose.translate(0.0, 0.15, 0.0);
			pose.rotate(Axis.YP.rotationDegrees(state.yaw - 90.0F));
			if (state.brick) {
				pose.rotate(Axis.ZP.rotationDegrees(state.age * -BRICK_TUMBLE));
				pose.rotate(Axis.XP.rotationDegrees(state.age * BRICK_ROLL));
				pose.scale(BRICK_SCALE, BRICK_SCALE, BRICK_SCALE);
				for (int i = 0; i < BRICK_LAYERS; i++) {
					pose.pushPose();
					pose.translate(0.0F, 0.0F, (i - 2.0F) * BRICK_GAP);
					state.item.submit(pose, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
					pose.popPose();
				}
			} else {
				pose.rotate(Axis.ZP.rotationDegrees(state.tumble));
				pose.scale(0.6F, 0.6F, 0.6F);
				state.item.submit(pose, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
			pose.popPose();
			super.submit(state, pose, queue, camera);
		}
	}

	public static class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw;
		float tumble;
		boolean brick;
		float age;
	}
}
