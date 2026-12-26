package com.felgyle.ir.client;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.client.cosmetic.CosmeticHeadLayer;
import com.felgyle.ir.client.gui.CrucibleScreen;
import com.felgyle.ir.client.gui.MailboxScreen;
import com.felgyle.ir.client.gui.PackageScreen;
import com.felgyle.ir.client.gui.SewingTableScreen;
import com.felgyle.ir.client.hat.SomieItemModel;
import com.felgyle.ir.client.holddrop.HoldDropClient;
import com.felgyle.ir.client.holddrop.ThrownThingRenderer;
import com.felgyle.ir.client.holddrop.ThrownWeaponRenderer;
import com.felgyle.ir.client.ic2.Ic2ClientIntegration;
import com.felgyle.ir.client.inventory.ExpandableInventoryController;
import com.felgyle.ir.client.mail.MailClientNetworking;
import com.felgyle.ir.client.model.CourierBatModel;
import com.felgyle.ir.client.model.GeckoModel;
import com.felgyle.ir.client.model.JumpingSpiderModel;
import com.felgyle.ir.client.model.OtterModel;
import com.felgyle.ir.client.model.PigeonModel;
import com.felgyle.ir.client.model.RolyPolyModel;
import com.felgyle.ir.client.model.SnailModel;
import com.felgyle.ir.client.model.ToucanModel;
import com.felgyle.ir.client.particle.RubberLeavesParticle;
import com.felgyle.ir.client.renderer.CourierBatRenderer;
import com.felgyle.ir.client.renderer.CritterRenderer;
import com.felgyle.ir.client.renderer.PigeonRenderer;
import com.felgyle.ir.client.renderer.SewingTableRenderer;
import com.felgyle.ir.client.renderer.SnailRenderer;
import com.felgyle.ir.client.sound.SewingTableSoundController;
import com.felgyle.ir.cosmetic.CosmeticSlot;
import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModMenus;
import com.felgyle.ir.registry.ModParticles;
import com.felgyle.ir.world.level.block.CrucibleBlock;
import com.felgyle.ir.world.level.block.entity.SewingTableBlockEntity;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class IndustrialReNewClient implements ClientModInitializer {
	public static final ModelLayerLocation RUBBER_BOAT_LAYER = new ModelLayerLocation(
		IndustrialReNew.id("boat/rubber"),
		"main"
	);
	public static final ModelLayerLocation RUBBER_CHEST_BOAT_LAYER = new ModelLayerLocation(
		IndustrialReNew.id("chest_boat/rubber"),
		"main"
	);
	private static final Identifier[] JUMPING_SPIDER_TEXTURES = new Identifier[8];
	private static final Identifier[][] ROLY_POLY_TEXTURES = new Identifier[7][4];

	static {
		for (int i = 0; i < 8; i++) {
			JUMPING_SPIDER_TEXTURES[i] = IndustrialReNew.id("textures/entity/jumping_spider/jumping_spider_" + (i + 1) + ".png");
		}
		for (int v = 0; v < 7; v++) {
			for (int f = 0; f < 4; f++) {
				ROLY_POLY_TEXTURES[v][f] = IndustrialReNew.id("textures/entity/roly_poly/roly_poly_" + (v + 1) + "_f" + f + ".png");
			}
		}
	}

	@Override
	public void onInitializeClient() {
		ModKeyBindings.initialize();
		ModelLayerRegistry.registerModelLayer(RUBBER_BOAT_LAYER, BoatModel::createBoatModel);
		ModelLayerRegistry.registerModelLayer(RUBBER_CHEST_BOAT_LAYER, BoatModel::createChestBoatModel);
		ModelLayerRegistry.registerModelLayer(GeckoModel.LAYER_LOCATION, GeckoModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(ToucanModel.LAYER_LOCATION, ToucanModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(OtterModel.LAYER_LOCATION, OtterModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(JumpingSpiderModel.LAYER_LOCATION, JumpingSpiderModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(RolyPolyModel.LAYER_LOCATION, RolyPolyModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(PigeonModel.LAYER_LOCATION, PigeonModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(PigeonModel.LETTER_BEAK_LAYER, PigeonModel::createLetterInBeakLayer);
		ModelLayerRegistry.registerModelLayer(CourierBatModel.LAYER_LOCATION, CourierBatModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(CourierBatModel.BACKPACK_LAYER, CourierBatModel::createBackpackLayer);
		ModelLayerRegistry.registerModelLayer(CourierBatModel.LETTER_LAYER, CourierBatModel::createLetterLayer);
		ModelLayerRegistry.registerModelLayer(SnailModel.LAYER_LOCATION, SnailModel::createBodyLayer);
		EntityRenderers.register(ModEntities.RUBBER_BOAT, context -> new BoatRenderer(context, RUBBER_BOAT_LAYER));
		EntityRenderers.register(ModEntities.RUBBER_CHEST_BOAT, context -> new BoatRenderer(context, RUBBER_CHEST_BOAT_LAYER));
		Identifier geckoTex = IndustrialReNew.id("textures/entity/gecko/gecko.png");
		Identifier babyGeckoTex = IndustrialReNew.id("textures/entity/gecko/baby_gecko.png");
		Identifier toucanTex = IndustrialReNew.id("textures/entity/toucan/toucan.png");
		Identifier babyToucanTex = IndustrialReNew.id("textures/entity/toucan/baby_toucan.png");
		Identifier otterTex = IndustrialReNew.id("textures/entity/otter/otter.png");
		Identifier babyOtterTex = IndustrialReNew.id("textures/entity/otter/baby_otter.png");

		EntityRenderers.register(
			ModEntities.GECKO,
			context -> new CritterRenderer<>(
				context,
				GeckoModel.LAYER_LOCATION,
				GeckoModel::new,
				0.34F,
				0.47F,
				state -> state.isBaby ? babyGeckoTex : geckoTex
			)
		);
		EntityRenderers.register(
			ModEntities.TOUCAN,
			context -> new CritterRenderer<>(
				context,
				ToucanModel.LAYER_LOCATION,
				ToucanModel::new,
				0.40F,
				0.52F,
				state -> state.isBaby ? babyToucanTex : toucanTex
			)
		);
		EntityRenderers.register(
			ModEntities.OTTER,
			context -> new CritterRenderer<>(
				context,
				OtterModel.LAYER_LOCATION,
				OtterModel::new,
				0.45F,
				0.95F,
				state -> state.isBaby ? babyOtterTex : otterTex
			)
		);
		EntityRenderers.register(
			ModEntities.JUMPING_SPIDER,
			context -> new CritterRenderer<>(
				context,
				JumpingSpiderModel.LAYER_LOCATION,
				JumpingSpiderModel::new,
				0.32F,
				0.72F,
				state -> JUMPING_SPIDER_TEXTURES[Mth.clamp(state.variant, 0, JUMPING_SPIDER_TEXTURES.length - 1)]
			)
		);
		EntityRenderers.register(
			ModEntities.ROLY_POLY,
			context -> new CritterRenderer<>(
				context,
				RolyPolyModel.LAYER_LOCATION,
				RolyPolyModel::new,
				0.30F,
				0.78F,
				state -> ROLY_POLY_TEXTURES[Mth.clamp(state.variant, 0, ROLY_POLY_TEXTURES.length - 1)][state.animFrame & 3]
			)
		);
		EntityRenderers.register(ModEntities.PIGEON, PigeonRenderer::new);
		EntityRenderers.register(ModEntities.CHARRED_PIGEON, PigeonRenderer::new);
		EntityRenderers.register(ModEntities.COURIER_BAT, CourierBatRenderer::new);
		EntityRenderers.register(ModEntities.SNAIL, SnailRenderer::new);
		EntityRenderers.register(ModEntities.LOYAL_ITEM, ItemEntityRenderer::new);
		EntityRenderers.register(ModEntities.LOYAL_EXPERIENCE_ORB, ExperienceOrbRenderer::new);
		EntityRenderers.register(ModEntities.THROWN_WEAPON, ThrownWeaponRenderer::new);
		EntityRenderers.register(ModEntities.THROWN_THING, ThrownThingRenderer::new);
		HoldDropClient.initialize();
		Ic2ClientIntegration.initialize();
		BlockEntityRenderers.register(ModBlockEntities.SEWING_TABLE, SewingTableRenderer::new);
		BlockEntityRenderers.register(ModBlockEntities.PLUSHIE, com.felgyle.ir.client.renderer.PlushieBlockEntityRenderer::new);
		com.felgyle.ir.world.item.PlushieItem.setClientLocalNameSupplier(() -> {
			var p = net.minecraft.client.Minecraft.getInstance().player;
			return p != null ? p.getGameProfile().name() : null;
		});
		com.felgyle.ir.world.item.PlushieItem.setClientHasCapePredicate(profile -> {
			var mc = net.minecraft.client.Minecraft.getInstance();
			if (profile != null) {
				return mc.playerSkinRenderCache().getOrDefault(profile).playerSkin().cape() != null;
			}
			return mc.player != null && mc.player.getSkin().cape() != null;
		});
		ParticleProviderRegistry.getInstance().register(ModParticles.RUBBER_LEAVES, RubberLeavesParticle.Provider::new);
		MenuScreens.register(ModMenus.CRUCIBLE, CrucibleScreen::new);
		MenuScreens.register(ModMenus.SEWING_TABLE, SewingTableScreen::new);
		MenuScreens.register(ModMenus.MAILBOX, MailboxScreen::new);
		MenuScreens.register(ModMenus.PACKAGE_PACKING, PackageScreen::new);
		MailClientNetworking.initialize();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
			com.felgyle.ir.network.ExtraMechanicsNetworking.PancakeSquishPayload.TYPE,
			(payload, context) -> context.client().execute(() ->
				com.felgyle.ir.client.pancake.PancakeSquishTracker.record(payload.entityId(), payload.fatal())
			)
		);
		BlockColorRegistry.register(
			List.of(new BlockTintSource() {
				@Override
				public int color(final BlockState state) {
					return state.getValue(CrucibleBlock.CONTENT).tintColor();
				}

				@Override
				public Set<Property<?>> relevantProperties() {
					return Set.of(CrucibleBlock.CONTENT);
				}
			}),
			ModBlocks.CRUCIBLE
		);
		ItemModels.ID_MAPPER.put(IndustrialReNew.id("somie"), SomieItemModel.Unbaked.MAP_CODEC);
		ItemModels.ID_MAPPER.put(IndustrialReNew.id("plushie"), com.felgyle.ir.client.hat.PlushieItemModel.Unbaked.MAP_CODEC);
		com.felgyle.ir.client.AfkReturnSoundController.initialize();
		CosmeticSlot.setClientActivePredicate(ExpandableInventoryController::isCosmeticSlotActiveOnClient);
		SewingTableBlockEntity.setClientSoundHook(SewingTableSoundController::onClientTick);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
			if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
				registrationHelper.register(new CosmeticHeadLayer(avatarRenderer));
			}
		});
	}
}
