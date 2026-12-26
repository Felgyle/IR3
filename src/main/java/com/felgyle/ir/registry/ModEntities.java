package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.holddrop.mc.ThrownThing;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import com.felgyle.ir.trident.LoyalExperienceOrb;
import com.felgyle.ir.trident.LoyalItemEntity;
import com.felgyle.ir.world.entity.CharredPigeonEntity;
import com.felgyle.ir.world.entity.CourierBatEntity;
import com.felgyle.ir.world.entity.GeckoEntity;
import com.felgyle.ir.world.entity.JumpingSpiderEntity;
import com.felgyle.ir.world.entity.OtterEntity;
import com.felgyle.ir.world.entity.PigeonEntity;
import com.felgyle.ir.world.entity.RolyPolyEntity;
import com.felgyle.ir.world.entity.SnailEntity;
import com.felgyle.ir.world.entity.ToucanEntity;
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
	private static final ResourceKey<EntityType<?>> PIGEON_KEY = key("pigeon");
	private static final ResourceKey<EntityType<?>> CHARRED_PIGEON_KEY = key("charred_pigeon");
	private static final ResourceKey<EntityType<?>> COURIER_BAT_KEY = key("courier_bat");
	private static final ResourceKey<EntityType<?>> SNAIL_KEY = key("snail");
	private static final ResourceKey<EntityType<?>> LOYAL_ITEM_KEY = key("loyal_item");
	private static final ResourceKey<EntityType<?>> LOYAL_EXPERIENCE_ORB_KEY = key("loyal_experience_orb");
	private static final ResourceKey<EntityType<?>> THROWN_WEAPON_KEY = key("thrown_weapon");
	private static final ResourceKey<EntityType<?>> THROWN_THING_KEY = key("thrown_thing");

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

	public static final EntityType<PigeonEntity> PIGEON = registerCreature(
		PIGEON_KEY,
		PigeonEntity::new,
		0.50F,
		0.62F,
		0.48F
	);

	public static final EntityType<CharredPigeonEntity> CHARRED_PIGEON = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		CHARRED_PIGEON_KEY,
		EntityType.Builder.of(CharredPigeonEntity::new, MobCategory.CREATURE)
			.fireImmune()
			.sized(0.50F, 0.62F)
			.eyeHeight(0.48F)
			.clientTrackingRange(8)
			.build(CHARRED_PIGEON_KEY)
	);

	public static final EntityType<CourierBatEntity> COURIER_BAT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		COURIER_BAT_KEY,
		EntityType.Builder.of(CourierBatEntity::new, MobCategory.AMBIENT)
			.sized(0.5F, 0.9F)
			.eyeHeight(0.45F)
			.clientTrackingRange(8)
			.build(COURIER_BAT_KEY)
	);

	public static final EntityType<SnailEntity> SNAIL = registerCreature(
		SNAIL_KEY,
		SnailEntity::new,
		0.90F,
		0.95F,
		0.42F
	);

	public static final EntityType<LoyalItemEntity> LOYAL_ITEM = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		LOYAL_ITEM_KEY,
		EntityType.Builder.<LoyalItemEntity>of(LoyalItemEntity::new, MobCategory.MISC)
			.noLootTable()
			.sized(0.25F, 0.25F)
			.clientTrackingRange(6)
			.updateInterval(20)
			.build(LOYAL_ITEM_KEY)
	);

	public static final EntityType<LoyalExperienceOrb> LOYAL_EXPERIENCE_ORB = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		LOYAL_EXPERIENCE_ORB_KEY,
		EntityType.Builder.<LoyalExperienceOrb>of(LoyalExperienceOrb::new, MobCategory.MISC)
			.noLootTable()
			.sized(0.5F, 0.5F)
			.clientTrackingRange(6)
			.updateInterval(20)
			.build(LOYAL_EXPERIENCE_ORB_KEY)
	);

	public static final EntityType<ThrownWeapon> THROWN_WEAPON = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		THROWN_WEAPON_KEY,
		EntityType.Builder.<ThrownWeapon>of(ThrownWeapon::new, MobCategory.MISC)
			.noLootTable()
			.sized(0.5F, 0.5F)
			.clientTrackingRange(4)
			.updateInterval(20)
			.build(THROWN_WEAPON_KEY)
	);

	public static final EntityType<ThrownThing> THROWN_THING = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		THROWN_THING_KEY,
		EntityType.Builder.<ThrownThing>of(ThrownThing::new, MobCategory.MISC)
			.noLootTable()
			.sized(0.3F, 0.3F)
			.clientTrackingRange(4)
			.updateInterval(2)
			.build(THROWN_THING_KEY)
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
		FabricDefaultAttributeRegistry.register(PIGEON, PigeonEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CHARRED_PIGEON, CharredPigeonEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(COURIER_BAT, CourierBatEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SNAIL, SnailEntity.createAttributes());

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
		SpawnPlacements.register(
			PIGEON,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING,
			PigeonEntity::checkPigeonSpawnRules
		);
		SpawnPlacements.register(
			CHARRED_PIGEON,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			CharredPigeonEntity::checkCharredSpawnRules
		);
		SpawnPlacements.register(
			SNAIL,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			SnailEntity::checkSnailSpawnRules
		);
	}
}
