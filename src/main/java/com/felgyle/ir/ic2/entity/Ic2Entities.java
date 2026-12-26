package com.felgyle.ir.ic2.entity;

import com.felgyle.ir.IndustrialReNew;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registers all IC2 Classic vehicle entities:
 * - 6 EU Energy Minecarts (BatBox, MFE, MFSU, PESU, ESU, ISU)
 * - 2 Specialty Boats (Inflatable Rubber Boat & Fireproof Carbon Boat)
 */
public final class Ic2Entities {
	public static final EntityType<Ic2EnergyMinecartEntity> BATBOX_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.BATBOX);
	public static final EntityType<Ic2EnergyMinecartEntity> MFE_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.MFE);
	public static final EntityType<Ic2EnergyMinecartEntity> MFSU_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.MFSU);
	public static final EntityType<Ic2EnergyMinecartEntity> PESU_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.PESU);
	public static final EntityType<Ic2EnergyMinecartEntity> ESU_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.ESU);
	public static final EntityType<Ic2EnergyMinecartEntity> ISU_MINECART = registerCart(Ic2EnergyMinecartEntity.CartTier.ISU);

	public static final EntityType<Ic2BoatEntity> IC2_RUBBER_BOAT = register(
		"ic2_rubber_boat",
		EntityType.Builder.<Ic2BoatEntity>of(Ic2BoatEntity::createRubber, MobCategory.MISC)
			.sized(1.375F, 0.5625F)
			.eyeHeight(0.5625F)
			.clientTrackingRange(10)
	);

	public static final EntityType<Ic2BoatEntity> CARBON_BOAT = register(
		"carbon_boat",
		EntityType.Builder.<Ic2BoatEntity>of(Ic2BoatEntity::createCarbon, MobCategory.MISC)
			.fireImmune()
			.sized(1.375F, 0.5625F)
			.eyeHeight(0.5625F)
			.clientTrackingRange(10)
	);

	private Ic2Entities() {
	}

	private static EntityType<Ic2EnergyMinecartEntity> registerCart(final Ic2EnergyMinecartEntity.CartTier tier) {
		return register(
			tier.id,
			EntityType.Builder.<Ic2EnergyMinecartEntity>of((type, level) -> new Ic2EnergyMinecartEntity(type, level, tier), MobCategory.MISC)
				.sized(0.98F, 0.7F)
				.passengerAttachments(0.1875F)
				.clientTrackingRange(8)
		);
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, IndustrialReNew.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void initialize() {
	}
}
