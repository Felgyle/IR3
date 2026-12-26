package com.felgyle.ir.trident;

import com.felgyle.ir.mixin.ItemEntityAccessor;
import com.felgyle.ir.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Item drop that flies straight back to the player who killed the mob with Loyalty.
 */
public class LoyalItemEntity extends ItemEntity {
	private static final EntityDataAccessor<Byte> DATA_LOYALTY = SynchedEntityData.defineId(LoyalItemEntity.class, EntityDataSerializers.BYTE);
	private static final int LIFETIME = 6000;
	private static final int INFINITE_LIFETIME = -32768;

	public LoyalItemEntity(final EntityType<? extends ItemEntity> entityType, final Level level) {
		super(entityType, level);
	}

	public LoyalItemEntity(final ItemEntity itemEntity, final Entity thrower, final int loyaltyLevel) {
		super(ModEntities.LOYAL_ITEM, itemEntity.level());
		this.setItem(itemEntity.getItem().copy());
		this.copyPosition(itemEntity);
		((ItemEntityAccessor) this).ir$setAge(itemEntity.getAge());
		((ItemEntityAccessor) this).ir$setBobOffs(itemEntity.bobOffs);
		this.setThrower(thrower);
		setLoyaltyLevel(this.getEntityData(), DATA_LOYALTY, loyaltyLevel);
	}

	public static void setLoyaltyLevel(
		final SynchedEntityData entityData,
		final EntityDataAccessor<Byte> dataAccessor,
		final int loyaltyLevel
	) {
		if (loyaltyLevel < 1) {
			throw new IllegalStateException("Loyalty level missing from loyal item entity, was " + loyaltyLevel);
		}
		entityData.set(dataAccessor, (byte) loyaltyLevel);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LOYALTY, (byte) 0);
	}

	@Override
	public void tick() {
		if (!this.getItem().isEmpty()) {
			if (this.getOwner() instanceof Player player && EntitySelector.NO_SPECTATORS.test(player)) {
				LoyalDropsHandler.tickLoyalEntity(this, player, this.getEntityData().get(DATA_LOYALTY));
				int currentAge = this.getAge();
				if (currentAge != INFINITE_LIFETIME) {
					((ItemEntityAccessor) this).ir$setAge(currentAge + 1);
				}
				if (!this.level().isClientSide() && this.getAge() >= LIFETIME) {
					this.discard();
				}
			} else if (!this.level().isClientSide()) {
				super.tick();
			}
		} else {
			super.tick();
		}
	}
}
