package com.felgyle.ir.trident;

import com.felgyle.ir.mixin.ExperienceOrbAccessor;
import com.felgyle.ir.registry.ModEntities;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Experience orb that flies straight back to the player who killed the mob with Loyalty.
 */
public class LoyalExperienceOrb extends ExperienceOrb {
	public static final String TAG_OWNER = "Owner";
	private static final String TAG_LOYALTY = "Loyalty";
	private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_OWNER = SynchedEntityData.defineId(
		LoyalExperienceOrb.class,
		EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE
	);
	private static final EntityDataAccessor<Byte> DATA_LOYALTY = SynchedEntityData.defineId(
		LoyalExperienceOrb.class,
		EntityDataSerializers.BYTE
	);
	private static final int LIFETIME = 6000;

	public LoyalExperienceOrb(
		final ServerLevel level,
		final Vec3 pos,
		final int value,
		final @Nullable UUID owner,
		final int loyaltyLevel
	) {
		super(ModEntities.LOYAL_EXPERIENCE_ORB, level);
		this.setPos(pos);
		this.setYRot(this.random.nextFloat() * 360.0F);
		Vec3 randomMovement = new Vec3(
			(this.random.nextDouble() * 0.2 - 0.1) * 2.0,
			this.random.nextDouble() * 0.2 * 2.0,
			(this.random.nextDouble() * 0.2 - 0.1) * 2.0
		);
		double size = this.getBoundingBox().getSize();
		this.setDeltaMovement(randomMovement);
		if (!level.noCollision(this.getBoundingBox())) {
			this.unstuckIfPossible(size);
		}
		this.getEntityData().set(DATA_VALUE, value);
		this.getEntityData().set(DATA_OWNER, Optional.ofNullable(owner).map(EntityReference::of));
		LoyalItemEntity.setLoyaltyLevel(this.getEntityData(), DATA_LOYALTY, loyaltyLevel);
	}

	public LoyalExperienceOrb(final EntityType<? extends ExperienceOrb> entityType, final Level level) {
		super(entityType, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_OWNER, Optional.empty());
		builder.define(DATA_LOYALTY, (byte) 0);
	}

	@Override
	public void tick() {
		Player player = this.getOwningPlayer();
		byte loyalty = this.getEntityData().get(DATA_LOYALTY);
		if (player != null && loyalty > 0 && player.isAlive() && player.level() == this.level()) {
			LoyalDropsHandler.tickLoyalEntity(this, player, loyalty);
			ExperienceOrbAccessor accessor = (ExperienceOrbAccessor) this;
			int nextAge = accessor.ir$getAge() + 1;
			accessor.ir$setAge(nextAge);
			if (nextAge >= LIFETIME) {
				this.discard();
			}
		} else {
			this.noPhysics = false;
			if (!this.level().isClientSide()) {
				super.tick();
			}
		}
	}

	private Optional<EntityReference<LivingEntity>> getOwnerReference() {
		return this.getEntityData().get(DATA_OWNER);
	}

	private @Nullable Player getOwningPlayer() {
		Optional<LivingEntity> owner = this.getOwnerReference()
			.map(entityReference -> entityReference.getEntity(this.level(), LivingEntity.class))
			.filter(EntitySelector.NO_SPECTATORS);
		return owner.isPresent() && owner.get() instanceof Player player ? player : null;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput compound) {
		super.addAdditionalSaveData(compound);
		this.getOwnerReference().ifPresent(entityReference -> entityReference.store(compound, TAG_OWNER));
		compound.putByte(TAG_LOYALTY, this.getEntityData().get(DATA_LOYALTY));
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput compound) {
		super.readAdditionalSaveData(compound);
		this.getEntityData().set(DATA_OWNER, Optional.ofNullable(EntityReference.read(compound, TAG_OWNER)));
		byte loyalty = compound.getByteOr(TAG_LOYALTY, (byte) 0);
		if (loyalty > 0) {
			this.getEntityData().set(DATA_LOYALTY, loyalty);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket(final ServerEntity entity) {
		return new ClientboundAddEntityPacket(this, entity);
	}
}
