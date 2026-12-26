package com.felgyle.ir.trident;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Better Tridents entity sub-predicate matching any entity in water or rain
 * so Impaling deals bonus damage against wet mobs (Bedrock parity).
 */
public final class WetEntityPredicate implements EntitySubPredicate {
	public static final WetEntityPredicate INSTANCE = new WetEntityPredicate();
	public static final Codec<WetEntityPredicate> CODEC = MapCodec.unitCodec(INSTANCE);

	private WetEntityPredicate() {
	}

	@Override
	public boolean matches(final Entity entity, final ServerLevel level, final @Nullable Vec3 position) {
		return entity.isInWaterOrRain();
	}
}
