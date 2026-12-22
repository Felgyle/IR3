package com.felgyle.ir.client.renderer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.SnailModel;
import com.felgyle.ir.client.renderer.state.SnailRenderState;
import com.felgyle.ir.world.entity.SnailEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renderer for Wild Snail (~0.88 blocks tall) and Mail Snail (~1.27 blocks tall with flagpole) at scale 0.45F.
 */
public class SnailRenderer extends MobRenderer<SnailEntity, SnailRenderState, SnailModel> {
	private static final Identifier MAIL_TEXTURE = IndustrialReNew.id("textures/entity/snail/snail_mail.png");
	private static final Identifier WILD_TEXTURE = IndustrialReNew.id("textures/entity/snail/snail_wild.png");

	public SnailRenderer(final EntityRendererProvider.Context context) {
		super(context, new SnailModel(context.bakeLayer(SnailModel.LAYER_LOCATION)), 0.46F);
	}

	@Override
	public SnailRenderState createRenderState() {
		return new SnailRenderState();
	}

	@Override
	public void extractRenderState(final SnailEntity entity, final SnailRenderState state, final float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.mailCourier = entity.isMailCourier();
	}

	@Override
	protected void scale(final SnailRenderState state, final PoseStack poseStack) {
		float s = state.isBaby ? 0.26F : 0.45F;
		poseStack.scale(s, s, s);
	}

	@Override
	public Identifier getTextureLocation(final SnailRenderState state) {
		return state.mailCourier ? MAIL_TEXTURE : WILD_TEXTURE;
	}
}
