package com.felgyle.ir.client.holddrop;

import com.felgyle.ir.holddrop.mc.Throwing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class JavelinHold {
	private static final float GRIP = 0.35F;
	private static final float HEAVY_SIZE = 0.8F;
	private static final float WRAP = 0.42F;
	private static final float TRIDENT_BUTT = 27.0F;
	private static final float TRIDENT_LENGTH = 31.0F;
	private static TridentModel trident;

	private JavelinHold() {
	}

	public static boolean takes(final LivingEntity entity, final HumanoidArm arm, final ItemStack stack) {
		return entity instanceof Player
			&& !stack.isEmpty()
			&& arm == entity.getMainArm()
			&& (ThrowPose.javelin(entity.getId()) || ThrowPose.heavyWay(entity.getId()) != null);
	}

	public static boolean third(
		final HumanoidModel<?> model,
		final AvatarRenderState state,
		final HumanoidArm arm,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light
	) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !(mc.level.getEntity(state.id) instanceof LivingEntity entity)) {
			return false;
		}
		ItemStack stack = entity.getMainHandItem();
		if (!takes(entity, arm, stack)) {
			return false;
		}
		float[] way = ThrowPose.javelin(entity.getId()) ? null : ThrowPose.heavyWay(entity.getId());
		if (way != null) {
			heavyThird(model, state, entity, arm, stack, pose, queue, light, way);
			return true;
		}
		pose.pushPose();
		model.translateToHand(state, arm, pose);
		ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
		pose.translate((arm == HumanoidArm.LEFT ? 1.0F : -1.0F) / 16.0F, 0.625F, -0.125F);
		pose.rotate(Axis.XP.rotation(-part.xRot));
		pose.rotate(Axis.YP.rotation(-part.yRot));
		pose.rotate(Axis.ZP.rotation(-part.zRot));
		pose.rotate(Axis.YP.rotation(model.head.yRot));
		pose.rotate(Axis.XP.rotation(model.head.xRot));
		pose.rotate(Axis.XP.rotationDegrees(180.0F));
		pose.rotate(Axis.XP.rotationDegrees(-8.0F));
		draw(stack, pose, queue, light, 0.9F, entity);
		pose.popPose();
		return true;
	}

	private static void heavyThird(
		final HumanoidModel<?> model,
		final AvatarRenderState state,
		final LivingEntity entity,
		final HumanoidArm arm,
		final ItemStack stack,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light,
		final float[] way
	) {
		pose.pushPose();
		model.translateToHand(state, arm, pose);
		ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
		pose.translate((arm == HumanoidArm.LEFT ? 1.0F : -1.0F) / 16.0F, 0.625F, -0.125F);
		pose.rotate(Axis.XP.rotation(-part.xRot));
		pose.rotate(Axis.YP.rotation(-part.yRot));
		pose.rotate(Axis.ZP.rotation(-part.zRot));
		Vector3f z = new Vector3f(way[0], way[1], way[2]).normalize();
		Vector3f y = new Vector3f(z).cross(new Vector3f(1.0F, 0.0F, 0.0F));
		if (y.lengthSquared() < 1.0E-6F) {
			y.set(0.0F, -1.0F, 0.0F);
		}
		y.normalize();
		Vector3f x = new Vector3f(y).cross(z).normalize();
		pose.rotate(new Quaternionf().setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z)));
		draw(stack, pose, queue, light, HEAVY_SIZE, entity, 0.15F);
		pose.popPose();
	}

	public static void draw(
		final ItemStack stack,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light,
		final float size,
		final Entity holder
	) {
		draw(stack, pose, queue, light, size, holder, GRIP);
	}

	public static void draw(
		final ItemStack stack,
		final PoseStack pose,
		final SubmitNodeCollector queue,
		final int light,
		final float size,
		final Entity holder,
		final float grip
	) {
		pose.pushPose();
		pose.scale(size, size, size);
		if (stack.is(Items.TRIDENT)) {
			if (trident == null) {
				trident = new TridentModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.TRIDENT));
			}
			pose.translate(0.0F, 0.0F, (TRIDENT_BUTT - grip * TRIDENT_LENGTH) / 16.0F);
			pose.rotate(Axis.YP.rotationDegrees(-90.0F));
			pose.rotate(Axis.ZP.rotationDegrees(90.0F));
			if (stack.hasFoil()) {
				queue.submitModel(trident, Unit.INSTANCE, pose, RenderTypes.entitySolidGlint(TridentModel.TEXTURE), light, OverlayTexture.NO_OVERLAY, 0);
			} else {
				queue.submitModel(trident, Unit.INSTANCE, pose, TridentModel.TEXTURE, light, OverlayTexture.NO_OVERLAY, 0);
			}
		} else {
			float scale = 1.4F;
			pose.rotate(Axis.YP.rotationDegrees(-90.0F));
			pose.translate((0.5F - (Throwing.pointLeft(stack) ? WRAP : grip)) * 1.4142F * scale, 0.0F, 0.0F);
			pose.scale(scale, scale, scale);
			pose.rotate(Axis.ZP.rotationDegrees(Throwing.pointLeft(stack) ? -135.0F : -45.0F));
			ItemStackRenderState picture = new ItemStackRenderState();
			Minecraft.getInstance().getItemModelResolver().updateForNonLiving(picture, stack, ItemDisplayContext.NONE, holder);
			picture.submit(pose, queue, light, OverlayTexture.NO_OVERLAY, 0);
		}
		pose.popPose();
	}
}
