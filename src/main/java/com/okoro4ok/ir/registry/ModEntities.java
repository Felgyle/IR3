package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.entity.GeckoEntity;
import com.okoro4ok.ir.world.entity.JumpingSpiderEntity;
import com.okoro4ok.ir.world.entity.OtterEntity;
import com.okoro4ok.ir.world.entity.RolyPolyEntity;
import com.okoro4ok.ir.world.entity.ToucanEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Registers entities, default attributes, and spawn placements for Industrial ReNew.
 */
public final class ModEntities {
	private static final ResourceKey<EntityType<?>> RUBBER_BOAT_KEY = key("rubber_boat");
	private static final ResourceKey<EntityType<?>> RUBBER_CHEST_BOAT_KEY = key("rubber_chest_boat");
	private static final ResourceKey<EntityType<?>> GECKO_KEY = key("gecko");
	private static final ResourceKey<EntityType<?>> TOUCAN_KEY = key("toucan");
	private static final ResourceKey<EntityType<?>> OTTER_KEY = key("otter");
	private static final ResourceKey<EntityType<?>> JUMPING_SPIDER_KEY = key("jumping_spider");
	private static final ResourceKey<EntityType<?>> ROLY_POLY_KEY = key("roly_poly");

	public static final EntityType<Boat> RUBBER_BOAT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		RUBBER_BOAT_KEY,
		EntityType.Builder.<Boat>of((type, level) -> new Boat(type, level, () -> ModItems.RUBBER_BOAT), MobCategory.MISC)
			.noLootTable()
			.sized(1.375F, 0.5625F)
			.eyeHeight(0.5625F)
			.clientTrackingRange(10)
			.build(RUBBER_BOAT_KEY)
	);

	public static final EntityType<ChestBoat> RUBBER_CHEST_BOAT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		RUBBER_CHEST_BOAT_KEY,
		EntityType.Builder.<ChestBoat>of((type, level) -> new ChestBoat(type, level, () -> ModItems.RUBBER_CHEST_BOAT), MobCategory.MISC)
			.noLootTable()
			.sized(1.375F, 0.5625F)
			.eyeHeight(0.5625F)
			.clientTrackingRange(10)
			.build(RUBBER_CHEST_BOAT_KEY)
	);

	public static final EntityType<GeckoEntity> GECKO = registerCreature(
		GECKO_KEY,
		GeckoEntity::new,
		0.58F,
		0.40F,
		0.24F
	);

	public static final EntityType<ToucanEntity> TOUCAN = registerCreature(
		TOUCAN_KEY,
		ToucanEntity::new,
		0.60F,
		0.78F,
		0.62F
	);

	public static final EntityType<OtterEntity> OTTER = registerCreature(
		OTTER_KEY,
		OtterEntity::new,
		0.70F,
		0.55F,
		0.40F
	);

	public static final EntityType<JumpingSpiderEntity> JUMPING_SPIDER = registerCreature(
		JUMPING_SPIDER_KEY,
		JumpingSpiderEntity::new,
		0.55F,
		0.40F,
		0.24F
	);

	public static final EntityType<RolyPolyEntity> ROLY_POLY = registerCreature(
		ROLY_POLY_KEY,
		RolyPolyEntity::new,
		0.55F,
		0.35F,
		0.20F
	);

	private ModEntities() {
	}

	private static ResourceKey<EntityType<?>> key(final String path) {
		return ResourceKey.create(Registries.ENTITY_TYPE, IndustrialReNew.id(path));
	}

	private static <T extends Entity> EntityType<T> registerCreature(
		final ResourceKey<EntityType<?>> key,
		final EntityType.EntityFactory<T> factory,
		final float width,
		final float height,
		final float eyeHeight
	) {
		return Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			key,
			EntityType.Builder.of(factory, MobCategory.CREATURE)
				.sized(width, height)
				.eyeHeight(eyeHeight)
				.clientTrackingRange(8)
				.build(key)
		);
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(GECKO, GeckoEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(TOUCAN, ToucanEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(OTTER, OtterEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(JUMPING_SPIDER, JumpingSpiderEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ROLY_POLY, RolyPolyEntity.createAttributes());

		SpawnPlacements.register(
			GECKO,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Animal::checkAnimalSpawnRules
		);
		SpawnPlacements.register(
			TOUCAN,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING,
			ToucanEntity::checkToucanSpawnRules
		);
		SpawnPlacements.register(
			OTTER,
			SpawnPlacementTypes.NO_RESTRICTIONS,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			OtterEntity::checkOtterSpawnRules
		);
		SpawnPlacements.register(
			JUMPING_SPIDER,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Animal::checkAnimalSpawnRules
		);
		SpawnPlacements.register(
			ROLY_POLY,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Animal::checkAnimalSpawnRules
		);
	}
}
