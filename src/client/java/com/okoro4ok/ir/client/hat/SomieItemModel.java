package com.okoro4ok.ir.client.hat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.CuboidRotation;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.GeometryUtils;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Renders the Somie mini-doll hat directly from the geometry and display transforms of {@code ir:item/somie},
 * dynamically textured with the wearing/holding player's live skin (or the local player's skin in GUI).
 */
public final class SomieItemModel implements ItemModel {
	private static final int ALL_OVERLAY_PARTS_MASK =
		PlayerModelPart.HAT.getMask()
			| PlayerModelPart.JACKET.getMask()
			| PlayerModelPart.LEFT_SLEEVE.getMask()
			| PlayerModelPart.RIGHT_SLEEVE.getMask()
			| PlayerModelPart.RIGHT_PANTS_LEG.getMask()
			| PlayerModelPart.LEFT_PANTS_LEG.getMask();

	private final SomieSpecialRenderer specialRenderer;
	private final ModelRenderProperties properties;
	private final PlayerSkinRenderCache playerSkinRenderCache;
	private final Supplier<Vector3fc[]> extents;
	private final Matrix4fc transformation;

	private SomieItemModel(
		final SomieSpecialRenderer specialRenderer,
		final ModelRenderProperties properties,
		final PlayerSkinRenderCache playerSkinRenderCache,
		final Vector3fc[] extents,
		final Matrix4fc transformation
	) {
		this.specialRenderer = specialRenderer;
		this.properties = properties;
		this.playerSkinRenderCache = playerSkinRenderCache;
		this.extents = () -> extents;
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

		SomieRenderData renderData = this.resolveRenderData(item, owner);
		layer.setExtents(this.extents);
		layer.setLocalTransform(this.transformation);
		layer.setupSpecialModel(this.specialRenderer, renderData);
		output.appendModelIdentityElement(renderData);
		this.properties.applyToLayer(layer, displayContext);
	}

	private SomieRenderData resolveRenderData(final ItemStack item, final @Nullable ItemOwner owner) {
		ResolvableProfile profile = item.get(DataComponents.PROFILE);
		if (profile != null) {
			return new SomieRenderData(
				this.playerSkinRenderCache.getOrDefault(profile).playerSkin().body().texturePath(),
				ALL_OVERLAY_PARTS_MASK
			);
		}
		if (owner != null && owner.asLivingEntity() instanceof AbstractClientPlayer player) {
			return new SomieRenderData(player.getSkin().body().texturePath(), extractOverlayMask(player));
		}
		AbstractClientPlayer localPlayer = Minecraft.getInstance().player;
		if (localPlayer != null) {
			return new SomieRenderData(localPlayer.getSkin().body().texturePath(), extractOverlayMask(localPlayer));
		}
		return new SomieRenderData(DefaultPlayerSkin.getDefaultSkin().body().texturePath(), ALL_OVERLAY_PARTS_MASK);
	}

	private static int extractOverlayMask(final AbstractClientPlayer player) {
		int mask = 0;
		for (PlayerModelPart part : PlayerModelPart.values()) {
			if (player.isModelPartShown(part)) {
				mask |= part.getMask();
			}
		}
		return mask;
	}

	private record SomieRenderData(Identifier skinTexture, int overlayMask) {
	}

	private record BakedDollQuad(Vector3fc[] positions, float[] us, float[] vs, Vector3fc normal, int overlayPartMask) {
	}

	private record OverlayLayerSpec(PlayerModelPart part, float inflation, float uvOffsetU, float uvOffsetV) {
	}

	// Matches the 6 elements of assets/ir/models/item/somie.json (head, body, left arm, right arm, right leg, left leg)
	// and vanilla PlayerModel 64x64 skin overlay regions (+32/+16/-16 px shifts in normalized [0..1] UV space).
	private static final OverlayLayerSpec[] OVERLAY_SPECS = new OverlayLayerSpec[]{
		new OverlayLayerSpec(PlayerModelPart.HAT, 0.375F, 0.5F, 0.0F),
		new OverlayLayerSpec(PlayerModelPart.JACKET, 0.125F, 0.0F, 0.25F),
		new OverlayLayerSpec(PlayerModelPart.LEFT_SLEEVE, 0.125F, 0.25F, 0.0F),
		new OverlayLayerSpec(PlayerModelPart.RIGHT_SLEEVE, 0.125F, 0.0F, 0.25F),
		new OverlayLayerSpec(PlayerModelPart.RIGHT_PANTS_LEG, 0.125F, 0.0F, 0.25F),
		new OverlayLayerSpec(PlayerModelPart.LEFT_PANTS_LEG, 0.125F, -0.25F, 0.0F)
	};

	private static final class SomieSpecialRenderer implements SpecialModelRenderer<SomieRenderData> {
		private final List<BakedDollQuad> baseQuads;
		private final List<BakedDollQuad> overlayQuads;
		private final Vector3fc[] extents;

		private SomieSpecialRenderer(
			final List<BakedDollQuad> baseQuads,
			final List<BakedDollQuad> overlayQuads,
			final Vector3fc[] extents
		) {
			this.baseQuads = baseQuads;
			this.overlayQuads = overlayQuads;
			this.extents = extents;
		}

		@Override
		public void submit(
			final @Nullable SomieRenderData renderData,
			final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector,
			final int lightCoords,
			final int overlayCoords,
			final boolean hasFoil,
			final int outlineColor
		) {
			Identifier texture = renderData != null
				? renderData.skinTexture()
				: DefaultPlayerSkin.getDefaultSkin().body().texturePath();
			int overlayMask = renderData != null ? renderData.overlayMask() : ALL_OVERLAY_PARTS_MASK;
			RenderType renderType = RenderTypes.entityTranslucent(texture);
			submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
				Matrix4f poseMatrix = pose.pose();
				Vector3f pos = new Vector3f();
				Vector3f normal = new Vector3f();
				for (BakedDollQuad quad : this.baseQuads) {
					emitQuad(quad, pose, poseMatrix, pos, normal, buffer, overlayCoords, lightCoords);
				}
				for (BakedDollQuad quad : this.overlayQuads) {
					if ((overlayMask & quad.overlayPartMask()) != 0) {
						emitQuad(quad, pose, poseMatrix, pos, normal, buffer, overlayCoords, lightCoords);
					}
				}
			});
		}

		private static void emitQuad(
			final BakedDollQuad quad,
			final PoseStack.Pose pose,
			final Matrix4f poseMatrix,
			final Vector3f pos,
			final Vector3f normal,
			final com.mojang.blaze3d.vertex.VertexConsumer buffer,
			final int overlayCoords,
			final int lightCoords
		) {
			pose.transformNormal(quad.normal(), normal);
			for (int i = 0; i < 4; i++) {
				poseMatrix.transformPosition(quad.positions()[i], pos);
				buffer.addVertex(
					pos.x(),
					pos.y(),
					pos.z(),
					-1,
					quad.us()[i],
					quad.vs()[i],
					overlayCoords,
					lightCoords,
					normal.x(),
					normal.y(),
					normal.z()
				);
			}
		}

		@Override
		public void getExtents(final Consumer<Vector3fc> output) {
			for (Vector3fc extent : this.extents) {
				output.accept(extent);
			}
		}

		@Override
		public @Nullable SomieRenderData extractArgument(final ItemStack stack) {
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

			List<BakedDollQuad> baseQuads = new ArrayList<>();
			List<BakedDollQuad> overlayQuads = new ArrayList<>();
			List<Vector3fc> extentsList = new ArrayList<>();
			UnbakedGeometry geometry = resolvedModel.getTopGeometry();
			if (geometry instanceof UnbakedCuboidGeometry cuboidGeometry) {
				List<CuboidModelElement> elements = cuboidGeometry.elements();
				for (int i = 0; i < elements.size(); i++) {
					CuboidModelElement element = elements.get(i);
					bakeElement(element, 0.0F, 0.0F, 0.0F, 0, baseQuads, extentsList);
					if (i < OVERLAY_SPECS.length) {
						OverlayLayerSpec overlay = OVERLAY_SPECS[i];
						bakeElement(
							element,
							overlay.inflation(),
							overlay.uvOffsetU(),
							overlay.uvOffsetV(),
							overlay.part().getMask(),
							overlayQuads,
							extentsList
						);
					}
				}
			}

			Vector3fc[] extents = extentsList.toArray(Vector3fc[]::new);
			SomieSpecialRenderer renderer = new SomieSpecialRenderer(List.copyOf(baseQuads), List.copyOf(overlayQuads), extents);
			return new SomieItemModel(renderer, properties, context.playerSkinRenderCache(), extents, modelTransform);
		}

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		private static void bakeElement(
			final CuboidModelElement element,
			final float inflation,
			final float uvOffsetU,
			final float uvOffsetV,
			final int overlayPartMask,
			final List<BakedDollQuad> outQuads,
			final List<Vector3fc> outExtents
		) {
			Vector3fc rawFrom = element.from();
			Vector3fc rawTo = element.to();
			Vector3fc from = inflation == 0.0F
				? rawFrom
				: new Vector3f(rawFrom.x() - inflation, rawFrom.y() - inflation, rawFrom.z() - inflation);
			Vector3fc to = inflation == 0.0F
				? rawTo
				: new Vector3f(rawTo.x() + inflation, rawTo.y() + inflation, rawTo.z() + inflation);
			CuboidRotation rotation = element.rotation();
			for (Map.Entry<Direction, CuboidFace> entry : element.faces().entrySet()) {
				Direction facing = entry.getKey();
				CuboidFace face = entry.getValue();
				CuboidFace.UVs uvs = face.uvs();
				if (uvs == null) {
					continue;
				}
				FaceInfo faceInfo = FaceInfo.fromFacing(facing);
				Vector3fc[] positions = new Vector3fc[4];
				float[] us = new float[4];
				float[] vs = new float[4];
				for (int i = 0; i < 4; i++) {
					Vector3f vertex = faceInfo.getVertexInfo(i).select(from, to).div(16.0F);
					if (rotation != null) {
						vertex.sub(rotation.origin());
						rotation.transform().transformPosition(vertex);
						vertex.add(rotation.origin());
					}
					positions[i] = vertex;
					outExtents.add(vertex);
					us[i] = CuboidFace.getU(uvs, face.rotation(), i) + uvOffsetU;
					vs[i] = CuboidFace.getV(uvs, face.rotation(), i) + uvOffsetV;
				}
				Vector3f normal = new Vector3f();
				GeometryUtils.normal(positions[0], positions[1], positions[2], normal);
				if (!normal.isFinite() || normal.lengthSquared() < 1.0E-6F) {
					normal.set(facing.getUnitVec3f());
				}
				outQuads.add(new BakedDollQuad(positions, us, vs, normal, overlayPartMask));
			}
		}
	}
}
