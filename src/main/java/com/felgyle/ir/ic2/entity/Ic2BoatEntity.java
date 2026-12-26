package com.felgyle.ir.ic2.entity;

import com.felgyle.ir.ic2.Ic2Items;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * IC2 Classic Specialty Boats:
 * - Inflatable Rubber Boat: ultra-buoyant agile water craft.
 * - Carbon Boat: reinforced fireproof & lava-safe speed boat!
 */
public class Ic2BoatEntity extends Boat {
	private final boolean carbon;

	public Ic2BoatEntity(
		final EntityType<? extends Ic2BoatEntity> type,
		final Level level,
		final Supplier<Item> dropItem,
		final boolean carbon
	) {
		super(type, level, dropItem);
		this.carbon = carbon;
	}

	public boolean isCarbonBoat() {
		return this.carbon;
	}

	@Override
	public boolean fireImmune() {
		return this.carbon || super.fireImmune();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.carbon) {
			if (this.isOnFire()) {
				this.clearFire();
			}
			// Keep Carbon Boat gliding smoothly on lava as well as water!
			if (this.isInLava()) {
				Vec3 v = this.getDeltaMovement();
				this.setDeltaMovement(v.x * 1.12, Math.max(0.04, v.y + 0.08), v.z * 1.12);
			}
		} else if (this.isInWater()) {
			// Rubber Boat gets a gentle agility boost on water
			Vec3 v = this.getDeltaMovement();
			this.setDeltaMovement(v.x * 1.03, v.y, v.z * 1.03);
		}
	}

	public static Ic2BoatEntity createRubber(final EntityType<Ic2BoatEntity> type, final Level level) {
		return new Ic2BoatEntity(type, level, () -> Ic2Items.IC2_RUBBER_BOAT, false);
	}

	public static Ic2BoatEntity createCarbon(final EntityType<Ic2BoatEntity> type, final Level level) {
		return new Ic2BoatEntity(type, level, () -> Ic2Items.CARBON_BOAT, true);
	}
}
