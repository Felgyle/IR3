package com.felgyle.ir.client.renderer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.PigeonModel;
import com.felgyle.ir.client.renderer.layer.PigeonAccessoryLayer;
import com.felgyle.ir.client.renderer.state.PigeonRenderState;
import com.felgyle.ir.world.entity.CharredPigeonEntity;
import com.felgyle.ir.world.entity.PigeonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renderer for Envelope Pigeon (7 plumage textures) and Charred Pigeon (Nether ember texture),
 * supporting package backpacks, mailman cap, glowing charred fire, and 3D letter-in-beak!
 */
public class PigeonRenderer extends MobRenderer<PigeonEntity, PigeonRenderState, PigeonModel> {
	private static final Identifier[] PIGEON_TEXTURES = {
		IndustrialReNew.id("textures/entity/pigeon/pigeon_gray.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_white.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_brown.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_passenger.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_archimedes.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_ghost.png"),
		IndustrialReNew.id("textures/entity/pigeon/pigeon_charred.png")
	};
	private static final Identifier CHARRED_TEXTURE = IndustrialReNew.id("textures/entity/charred_pigeon/charred_pigeon.png");

	public PigeonRenderer(final EntityRendererProvider.Context context) {
		super(context, new PigeonModel(context.bakeLayer(PigeonModel.LAYER_LOCATION)), 0.30F);
		this.addLayer(new PigeonAccessoryLayer(this, context.bakeLayer(PigeonModel.LETTER_BEAK_LAYER)));
	}

	@Override
	public PigeonRenderState createRenderState() {
		return new PigeonRenderState();
	}

	@Override
	public void extractRenderState(final PigeonEntity entity, final PigeonRenderState state, final float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.variant = entity.getVariant();
		state.cargoType = entity.getCargoType();
		state.charred = entity instanceof CharredPigeonEntity;
		state.flying = !entity.onGround() || entity.isInCourierMission();
		state.flapAngle = Mth.lerp(partialTick, entity.oFlap, entity.flap);
	}

	@Override
	protected void scale(final PigeonRenderState state, final PoseStack poseStack) {
		float s = state.isBaby ? 0.55F : 0.85F;
		poseStack.scale(s, s, s);
	}

	@Override
	public Identifier getTextureLocation(final PigeonRenderState state) {
		if (state.charred) {
			return CHARRED_TEXTURE;
		}
		return PIGEON_TEXTURES[Mth.clamp(state.variant, 0, PIGEON_TEXTURES.length - 1)];
	}
}
