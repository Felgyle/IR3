package com.felgyle.ir.client.hat;

import com.felgyle.ir.client.renderer.PlushieMeshHelper;
import com.felgyle.ir.world.item.PlushieItem;
import com.felgyle.ir.world.level.block.PlushiePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Renders the player Plushie item (in GUI, hand, item frame, dropped on ground with Q, and worn on head)
 * using {@link PlushieMeshHelper} so textures, slim arms, back, and cape state match the placed block 1:1.
 * Display transforms are inherited directly from {@code ir:item/somie}.
 */
public final class PlushieItemModel implements ItemModel {
	private static final Vector3fc[] DOLL_EXTENTS = new Vector3fc[]{
		new Vector3f(0.10F, 0.0F, 0.0F),
		new Vector3f(0.90F, 0.90F, 0.95F)
	};

	private final PlushieSpecialRenderer specialRenderer;
	private final ModelRenderProperties properties;
	private final PlayerSkinRenderCache playerSkinRenderCache;
	private final Supplier<Vector3fc[]> extents;
	private final Matrix4fc transformation;

	private PlushieItemModel(
		final PlushieSpecialRenderer specialRenderer,
		final ModelRenderProperties properties,
		final PlayerSkinRenderCache playerSkinRenderCache,
		final Matrix4fc transformation
	) {
		this.specialRenderer = specialRenderer;
		this.properties = properties;
		this.playerSkinRenderCache = playerSkinRenderCache;
		this.extents = () -> DOLL_EXTENTS;
		this.transformation = transformation;
	}

	@Override
	public void update(
		final ItemStackRenderState output,
		final ItemStack item,
		final ItemModelResolver resolver,
		final ItemDisplayContext displayContext,
		final @Nullable ClientLevel level,
		final @Nullable ItemOwner owner,
		final int seed
	) {
		output.appendModelIdentityElement(this);
		ItemStackRenderState.LayerRenderState layer = output.newLayer();
		if (item.hasFoil()) {
			ItemStackRenderState.FoilType foilType = ItemStackRenderState.FoilType.STANDARD;
			layer.setFoilType(foilType);
			output.setAnimated();
			output.appendModelIdentityElement(foilType);
		}

		PlushieRenderData renderData = this.resolveRenderData(item, owner);
		layer.setExtents(this.extents);
		layer.setLocalTransform(this.transformation);
		layer.setupSpecialModel(this.specialRenderer, renderData);
		output.appendModelIdentityElement(renderData);
		this.properties.applyToLayer(layer, displayContext);
	}

	private PlushieRenderData resolveRenderData(final ItemStack item, final @Nullable ItemOwner owner) {
		boolean showCape = PlushieItem.isCapeEnabled(item);
		PlayerSkin skin;
		ResolvableProfile profile = item.get(DataComponents.PROFILE);
		if (profile != null) {
			skin = this.playerSkinRenderCache.getOrDefault(profile).playerSkin();
		} else if (owner != null && owner.asLivingEntity() instanceof AbstractClientPlayer player) {
			skin = player.getSkin();
		} else {
			AbstractClientPlayer localPlayer = Minecraft.getInstance().player;
			skin = localPlayer != null ? localPlayer.getSkin() : DefaultPlayerSkin.getDefaultSkin();
		}
		Identifier capeTex = skin.cape() != null ? skin.cape().texturePath() : null;
		return new PlushieRenderData(skin.body().texturePath(), capeTex, skin.model() == PlayerModelType.SLIM, showCape);
	}

	private record PlushieRenderData(
		Identifier skinTexture,
		@Nullable Identifier capeTexture,
		boolean slim,
		boolean showCape
	) {
	}

	private static final class PlushieSpecialRenderer implements SpecialModelRenderer<PlushieRenderData> {
		@Override
		public void submit(
			final @Nullable PlushieRenderData renderData,
			final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector,
			final int lightCoords,
			final int overlayCoords,
			final boolean hasFoil,
			final int outlineColor
		) {
			Identifier skin = renderData != null
				? renderData.skinTexture()
				: DefaultPlayerSkin.getDefaultSkin().body().texturePath();
			Identifier cape = renderData != null ? renderData.capeTexture() : null;
			boolean slim = renderData != null && renderData.slim();
			boolean showCape = renderData == null || renderData.showCape();

			poseStack.pushPose();
			poseStack.translate(0.5F, 0.0F, 0.5F);
			PlushieMeshHelper.submitDoll(poseStack, submitNodeCollector, skin, cape, slim, showCape, PlushiePose.SIT_DOWN, lightCoords, overlayCoords);
			poseStack.popPose();
		}

		@Override
		public void getExtents(final Consumer<Vector3fc> output) {
			for (Vector3fc extent : DOLL_EXTENTS) {
				output.accept(extent);
			}
		}

		@Override
		public @Nullable PlushieRenderData extractArgument(final ItemStack stack) {
			return null;
		}
	}

	public record Unbaked(Identifier base, Optional<Transformation> transformation) implements ItemModel.Unbaked {
		public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
			i -> i.group(
					Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
					Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(Unbaked::transformation)
				)
				.apply(i, Unbaked::new)
		);

		@Override
		public void resolveDependencies(final ResolvableModel.Resolver resolver) {
			resolver.markDependency(this.base);
		}

		@Override
		public ItemModel bake(final ItemModel.BakingContext context, final Matrix4fc transformation) {
			Matrix4fc modelTransform = Transformation.compose(transformation, this.transformation);
			ModelBaker baker = context.blockModelBaker();
			ResolvedModel resolvedModel = baker.getModel(this.base);
			TextureSlots textureSlots = resolvedModel.getTopTextureSlots();
			ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolvedModel, textureSlots);
			return new PlushieItemModel(new PlushieSpecialRenderer(), properties, context.playerSkinRenderCache(), modelTransform);
		}

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}
	}
}
