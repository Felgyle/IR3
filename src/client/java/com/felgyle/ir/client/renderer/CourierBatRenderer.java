package com.felgyle.ir.client.renderer;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.model.CourierBatModel;
import com.felgyle.ir.world.entity.CourierBatEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders Envelope's Night Courier Bat with its courier backpack texture.
 */
public class CourierBatRenderer extends MobRenderer<CourierBatEntity, LivingEntityRenderState, CourierBatModel> {
	private static final Identifier TEXTURE = IndustrialReNew.id("textures/entity/bat/misc/bat_backpack.png");

	public CourierBatRenderer(final EntityRendererProvider.Context context) {
		super(context, new CourierBatModel(context.bakeLayer(CourierBatModel.LAYER_LOCATION)), 0.25F);
	}

	@Override
	public LivingEntityRenderState createRenderState() {
		return new LivingEntityRenderState();
	}

	@Override
	public Identifier getTextureLocation(final LivingEntityRenderState state) {
		return TEXTURE;
	}
}
