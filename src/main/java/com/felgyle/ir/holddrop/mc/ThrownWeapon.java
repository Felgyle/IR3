package com.felgyle.ir.holddrop.mc;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownWeapon extends AbstractArrow {
   private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<Boolean> ENDLESS = SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> LONG = SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.BOOLEAN);
   static final int CATCH_AFTER = 10;
   private boolean dealtDamage;
   private int slot = -1;
   private float power = 1.0F;
   private UUID thrower;
   private boolean endless;

   public ThrownWeapon(EntityType<? extends ThrownWeapon> type, Level level) {
      super(type, level);
      this.pickup = Pickup.DISALLOWED;
   }

   public ThrownWeapon(Level level, LivingEntity owner, ItemStack stack, int slot, float power, boolean endless) {
      super(Loader.get().weapon(), owner, level, stack.copy(), null);
      this.endless = endless;
      this.entityData.set(ENDLESS, endless);
      this.setItem(stack);
      this.slot = slot;
      this.power = power;
      this.thrower = owner.getUUID();
      this.pickup = Pickup.DISALLOWED;
   }

   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(ITEM, ItemStack.EMPTY);
      builder.define(ENDLESS, false);
      builder.define(LONG, false);
   }

   protected ItemStack getDefaultPickupItem() {
      return ItemStack.EMPTY;
   }

   public boolean isEndless() {
      return this.endless || (Boolean)this.entityData.get(ENDLESS);
   }

   public boolean takable() {
      return this.isInGround() && !this.isEndless();
   }

   public ItemStack getItem() {
      return (ItemStack)this.entityData.get(ITEM);
   }

   private void setItem(ItemStack stack) {
      this.entityData.set(ITEM, stack.copy());
   }

   public boolean catchableBy(Player player) {
      return !this.isInGround() && !this.isEndless() && this.tickCount > 10 && this.thrower != null && this.thrower.equals(player.getUUID());
   }

   public boolean isLong() {
      return (Boolean)this.entityData.get(LONG);
   }

   void setLong(boolean value) {
      this.entityData.set(LONG, value);
   }

   public boolean isStuck() {
      return this.isInGround();
   }

   protected ItemStack getPickupItem() {
      return this.getItem().copy();
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (this.isLong() && this.level() instanceof ServerLevel server) {
         BlockState state = server.getBlockState(hit.getBlockPos());
         if (!state.isAir()) {
            Vec3 at = hit.getLocation();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 6, 0.06, 0.06, 0.06, 0.08);
         }
      }
   }

   protected SoundEvent getDefaultHitGroundSoundEvent() {
      return SoundEvents.TRIDENT_HIT_GROUND;
   }

   public void tick() {
      if (this.inGroundTime > 4) {
         this.dealtDamage = true;
         if (this.endless && !this.level().isClientSide()) {
            this.discard();
            return;
         }
      }

      if (!this.comeBack()) {
         super.tick();
         if (!this.level().isClientSide() && this.isInGround() && this.inGroundTime == 1) {
            this.limitStuck();
         }
      }
   }

   private void limitStuck() {
      int max = Throwing.rules().maxStuck;
      if (max > 0) {
         int cx = this.blockPosition().getX() >> 4;
         int cz = this.blockPosition().getZ() >> 4;
         AABB chunk = new AABB(cx << 4, this.level().getMinY(), cz << 4, (cx << 4) + 16, this.level().getMaxY(), (cz << 4) + 16);
         List<ThrownWeapon> stuck = this.level().getEntitiesOfClass(ThrownWeapon.class, chunk, ThrownWeapon::isStuck);
         if (stuck.size() > max) {
            stuck.sort((a, b) -> Integer.compare(b.inGroundTime, a.inGroundTime));

            for (int i = 0; i < stuck.size() - max; i++) {
               ThrownWeapon old = stuck.get(i);
               if (old != this) {
                  if (old.level() instanceof ServerLevel server) {
                     old.spawnAtLocation(server, old.getItem().copy(), 0.1F);
                  }

                  old.discard();
               }
            }
         }
      }
   }

   private boolean comeBack() {
      int loyalty = !this.level().isClientSide() && !Throwing.rules().enchantEffects ? 0 : Throwing.enchant(this.level(), Enchantments.LOYALTY, this.getItem());
      Entity owner = this.getOwner();
      if (!this.isNoPhysics() || loyalty > 0 && owner instanceof Player back && owner.isAlive() && !back.isSpectator() && owner.level() == this.level()) {
         if (loyalty > 0 && (this.dealtDamage || this.isNoPhysics()) && owner instanceof Player player && owner.isAlive() && !player.isSpectator()) {
            this.setNoPhysics(true);
            Vec3 way = owner.getEyePosition().subtract(this.position());
            this.setPosRaw(this.getX(), this.getY() + way.y * 0.015 * loyalty, this.getZ());
            if (this.level().isClientSide()) {
               this.yOld = this.getY();
            }

            this.setDeltaMovement(this.getDeltaMovement().scale(0.95).add(way.normalize().scale(0.05 * loyalty)));
            if (this.level().isClientSide() || !(way.lengthSqr() < 2.0)) {
               return false;
            } else if (this.isEndless()) {
               this.discard();
               return true;
            } else {
               ItemStack stack = this.getItem().copy();
               if (!give(player.getInventory(), stack, this.slot) && this.level() instanceof ServerLevel server) {
                  this.spawnAtLocation(server, stack, 0.1F);
               }

               this.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.0F);
               this.discard();
               return true;
            }
         } else {
            return false;
         }
      } else if (this.level().isClientSide()) {
         return false;
      } else {
         if (!this.isEndless() && this.level() instanceof ServerLevel server) {
            this.spawnAtLocation(server, this.getItem().copy(), 0.1F);
         }

         this.discard();
         return true;
      }
   }

   protected void tickDespawn() {
      if (!this.level().isClientSide() && this.isInGround()) {
         int minutes = Throwing.rules().weaponMinutes;
         if (minutes > 0 && this.inGroundTime > minutes * 1200) {
            ItemStack stack = this.getItem();
            if (!stack.isEmpty() && this.level() instanceof ServerLevel server) {
               this.spawnAtLocation(server, stack.copy(), 0.1F);
            }

            this.discard();
         }
      }
   }

   public boolean isPickable() {
      return !this.isEndless() && (this.isInGround() || this.tickCount > 10);
   }

   public float getPickRadius() {
      return this.isInGround() ? 0.35F : 0.15F;
   }

   public boolean shouldRender(double x, double y, double z) {
      return true;
   }

   protected boolean canHitEntity(Entity target) {
      return !(target instanceof ThrownWeapon) && !(target instanceof ThrownThing) && super.canHitEntity(target);
   }

   protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
      return this.dealtDamage ? null : super.findHitEntity(from, to);
   }

   protected void onHitEntity(EntityHitResult hit) {
      Entity target = hit.getEntity();
      ItemStack stack = this.getItem().copy();
      Entity owner = this.getOwner();
      this.dealtDamage = true;
      if (!Throwing.mayHurt(owner, target, this)) {
         this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01, -0.1, -0.01));
      } else {
         boolean head = Throwing.onHead(target, hit.getLocation());
         float damage = Throwing.damage(stack, target, this.power, owner)
            * (head ? Throwing.headFactor() : 1.0F)
            * (this.isLong() ? Throwing.longDamage() : 1.0F);
         boolean enchanted = Throwing.rules().enchantEffects;
         DamageSource source = Throwing.thrownBy(this, owner, stack);
         if (target.hurtOrSimulate(source, damage) && target instanceof LivingEntity living) {
            if (owner instanceof LivingEntity && enchanted && this.level() instanceof ServerLevel server) {
               EnchantmentHelper.doPostAttackEffects(server, living, source);
            }

            int fire = enchanted ? Throwing.enchant(this.level(), Enchantments.FIRE_ASPECT, stack) : 0;
            if (fire > 0) {
               living.igniteForSeconds(fire * 4);
            }

            int knock = enchanted ? Throwing.enchant(this.level(), Enchantments.KNOCKBACK, stack) : 0;
            Vec3 push = this.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            if (knock > 0 && push.lengthSqr() > 1.0E-6) {
               push = push.normalize().scale(knock * 0.6);
               living.push(push.x, 0.1, push.z);
            }

            this.doPostHurtEffects(living);
            if (head) {
               Throwing.headHit(living, hit.getLocation());
            }

            if (enchanted
               && this.level() instanceof ServerLevel server
               && server.isThundering()
               && Throwing.enchant(this.level(), Enchantments.CHANNELING, stack) > 0
               && server.canSeeSky(living.blockPosition())) {
               LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create(server, EntitySpawnReason.TRIGGERED);
               if (bolt != null) {
                  bolt.snapTo(Vec3.atBottomCenterOf(living.blockPosition()));
                  bolt.setCause(owner instanceof ServerPlayer sp ? sp : null);
                  server.addFreshEntity(bolt);
                  this.playSound((SoundEvent)SoundEvents.TRIDENT_THUNDER.value(), 5.0F, 1.0F);
               }
            }

            if (stack.isDamageableItem() && !(owner instanceof Player player && player.getAbilities().instabuild)) {
               boolean[] broke = new boolean[]{false};
               if (this.level() instanceof ServerLevel serverx) {
                  stack.hurtAndBreak(1, serverx, owner instanceof ServerPlayer sp ? sp : null, item -> broke[0] = true);
               }

               if (broke[0] || stack.isEmpty()) {
                  this.playSound((SoundEvent)SoundEvents.ITEM_BREAK.value(), 0.8F, 0.8F + this.level().getRandom().nextFloat() * 0.4F);
                  LogUtils.getLogger().info("Hold Drop to Throw KKP: a thrown {} broke on a hit", Throwing.idOf(this.getItem()));
                  this.discard();
                  return;
               }

               this.setItem(stack);
            }
         }

         if (this.endless) {
            this.discard();
         } else {
            this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01, -0.1, -0.01));
            this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
         }
      }
   }

   public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
      if (this.level().isClientSide()) {
         return (InteractionResult)(!this.takable() && !this.catchableBy(player) ? InteractionResult.PASS : InteractionResult.SUCCESS);
      } else {
         boolean mine = this.thrower == null || this.thrower.equals(player.getUUID());
         if (this.isEndless()) {
            return InteractionResult.PASS;
         } else if (!this.isInGround() && this.tickCount <= 10) {
            return InteractionResult.PASS;
         } else if (this.isInGround() || mine && Throwing.rules().catchThrows) {
            if (!mine
               && Throwing.rules().ownerOnly
               && !player.getAbilities().instabuild
               && !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
               player.sendOverlayMessage(Component.translatable("holddrop.msg.not_yours"));
               return InteractionResult.CONSUME;
            } else {
               ItemStack stack = this.getItem();
               if (stack.isEmpty()) {
                  this.discard();
                  return InteractionResult.CONSUME;
               } else if (!give(player.getInventory(), stack.copy(), mine ? this.slot : -1)) {
                  player.sendOverlayMessage(Component.translatable("holddrop.msg.full"));
                  return InteractionResult.CONSUME;
               } else {
                  this.level()
                     .playSound(
                        null,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        SoundEvents.ITEM_PICKUP,
                        SoundSource.PLAYERS,
                        0.4F,
                        1.4F + this.level().getRandom().nextFloat() * 0.3F
                     );
                  this.discard();
                  return InteractionResult.SUCCESS;
               }
            }
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   static boolean give(Inventory inv, ItemStack stack, int own) {
      if (own >= 0 && own < 9 && inv.getItem(own).isEmpty()) {
         inv.setItem(own, stack);
         return true;
      } else {
         for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).isEmpty()) {
               inv.setItem(i, stack);
               return true;
            }
         }

         return false;
      }
   }

   public void addAdditionalSaveData(ValueOutput out) {
      super.addAdditionalSaveData(out);
      if (!this.getItem().isEmpty()) {
         out.store("HoldDropItem", ItemStack.CODEC, this.getItem());
      }

      out.putBoolean("DealtDamage", this.dealtDamage);
      out.putInt("Slot", this.slot);
      out.putFloat("Power", this.power);
      out.putBoolean("Endless", this.endless);
      out.putBoolean("HoldDropLong", this.isLong());
      if (this.thrower != null) {
         out.store("Thrower", UUIDUtil.CODEC, this.thrower);
      }
   }

   public void readAdditionalSaveData(ValueInput in) {
      super.readAdditionalSaveData(in);
      in.read("HoldDropItem", ItemStack.CODEC).ifPresent(this::setItem);
      this.dealtDamage = in.getBooleanOr("DealtDamage", false);
      this.slot = in.getIntOr("Slot", -1);
      this.power = in.getFloatOr("Power", 1.0F);
      this.endless = in.getBooleanOr("Endless", false);
      this.entityData.set(ENDLESS, this.endless);
      this.entityData.set(LONG, in.getBooleanOr("HoldDropLong", false));
      this.thrower = (UUID)in.read("Thrower", UUIDUtil.CODEC).orElse(null);
      this.pickup = Pickup.DISALLOWED;
   }
}
