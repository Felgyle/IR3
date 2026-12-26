package com.felgyle.ir.holddrop.mc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownThing extends ThrowableItemProjectile {
   private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(ThrownThing.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> ENDLESS = SynchedEntityData.defineId(ThrownThing.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> HOOK = SynchedEntityData.defineId(ThrownThing.class, EntityDataSerializers.INT);
   private ItemStack carried = ItemStack.EMPTY;
   private float power = 1.0F;
   private boolean endless;
   private int hookTicks;
   private int hookLimit;

   public ThrownThing(EntityType<? extends ThrownThing> type, Level level) {
      super(type, level);
   }

   public ThrownThing(Level level, LivingEntity owner, ItemStack stack, float power, boolean endless) {
      super(Loader.get().thing(), owner, level, stack.copy());
      this.carried = stack.copy();
      this.power = power;
      this.endless = endless;
      this.entityData.set(ENDLESS, endless);
      this.setItem(stack);
      this.entityData.set(FULL, power >= 1.0F);
   }

   protected void defineSynchedData(Builder builder) {
      super.defineSynchedData(builder);
      builder.define(FULL, false);
      builder.define(ENDLESS, false);
      builder.define(HOOK, -1);
   }

   protected Item getDefaultItem() {
      return Items.STONE;
   }

   public boolean isLead() {
      return this.getItem().getItem() instanceof LeadItem;
   }

   public ItemStack shown() {
      return this.getItem();
   }

   public void tick() {
      if ((Integer)this.entityData.get(HOOK) >= 0) {
         this.holdOn();
      } else {
         super.tick();
         if (this.level().isClientSide()
            || !this.isAlive()
            || Throwing.kindOf(this.carried) != Throwing.Kind.LEAD
            || !Throwing.rules().lasso
            || this.getOwner() == null
            || this.getOwner().level() == this.level() && !(this.distanceTo(this.getOwner()) > Throwing.rules().lassoRange + 0.5F)) {
            if (this.level().isClientSide() && (Boolean)this.entityData.get(FULL) && this.tickCount < 20) {
               Vec3 v = this.getDeltaMovement();
               this.level().addParticle(ParticleTypes.CRIT, this.getX() - v.x * 0.5, this.getY() - v.y * 0.5, this.getZ() - v.z * 0.5, 0.0, 0.0, 0.0);
            }
         } else {
            this.reelBack(this.getOwner().level() == this.level() ? "holddrop.msg.lead_far" : null);
         }
      }
   }

   protected boolean canHitEntity(Entity target) {
      return (Integer)this.entityData.get(HOOK) < 0 && !(target instanceof ThrownWeapon) && !(target instanceof ThrownThing) && super.canHitEntity(target);
   }

   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      if (!this.level().isClientSide() && this.isAlive()) {
         Entity target = hit.getEntity();
         Entity owner = this.getOwner();
         Throwing.Kind kind = Throwing.kindOf(this.carried);
         if (!this.endless
            && target instanceof Player friend
            && friend != owner
            && owner instanceof Player
            && Throwing.rules().giveToPlayers
            && kind != Throwing.Kind.EGG) {
            ItemStack gift = this.carried.copy();
            if (friend.getInventory().add(gift)) {
               this.level().playSound(null, friend.getX(), friend.getY(), friend.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.5F);
               this.carried = gift.isEmpty() ? ItemStack.EMPTY : gift;
            }

            this.drop(false);
            this.discard();
         } else if (Throwing.isFeed(target, this.carried)) {
            if (Throwing.feed(target, owner, this.carried)) {
               this.carried = ItemStack.EMPTY;
            }

            this.drop(true);
            this.discard();
         } else if (kind == Throwing.Kind.LEAD && Throwing.rules().lasso) {
            String why = Throwing.lassoCheck(target, owner);
            if (why != null) {
               this.reelBack(why);
            } else if (target.distanceTo(owner) <= 9.0F) {
               Throwing.tie((Mob)target, owner);
               this.carried = ItemStack.EMPTY;
               this.discard();
            } else {
               this.hook(target, owner);
            }
         } else {
            float base = Throwing.thingDamage(this.carried, this.power);
            boolean hurt = base > 0.0F && Throwing.mayHurt(owner, target, this);
            if (hurt) {
               DamageSource source = Throwing.thrownBy(this, owner, this.carried);
               boolean head = Throwing.onHead(target, hit.getLocation());
               float damage = base * (head ? Throwing.headFactor() : 1.0F);
               if (target.hurtOrSimulate(source, damage) && target instanceof LivingEntity living) {
                  this.extras(living);
                  if (head) {
                     Throwing.headHit(living, hit.getLocation());
                  }
               }

               if (this.carried.getItem() instanceof BlockItem block) {
                  this.level()
                     .playSound(
                        null,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        block.getBlock().defaultBlockState().getSoundType().getHitSound(),
                        SoundSource.NEUTRAL,
                        1.0F,
                        0.8F
                     );
               }
            }

            if (kind == Throwing.Kind.BRICK) {
               boolean breaks = this.brickBreaks();
               this.crumbs(breaks ? 8 : 4, breaks);
               if (breaks) {
                  this.carried = ItemStack.EMPTY;
               }
            }
            boolean used = switch (kind) {
               case EGG -> Throwing.hatch(this, Throwing.under(target), this.carried);
               case BLOCK -> this.isAnvil() && Throwing.place(this, Throwing.under(target), this.carried);
               case BUCKET -> this.pourAt(Throwing.under(target));
               case FIRE -> {
                  this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
                  this.carried = ItemStack.EMPTY;
                  yield true;
               }
               case DRINK -> {
                  if (this.power >= 1.0F && Throwing.rules().drinkBreak && target instanceof LivingEntity living) {
                     Throwing.splashOn(this, living, this.carried);
                     this.shatter();
                     yield true;
                  } else {
                     yield false;
                  }
               }
               default -> false;
            };
            if (!used) {
               this.drop(true);
            }

            this.discard();
         }
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide() && this.isAlive()) {
         if (Throwing.kindOf(this.carried) == Throwing.Kind.LEAD && Throwing.rules().lasso) {
            this.reelBack(null);
         } else if (Throwing.kindOf(this.carried) == Throwing.Kind.BRICK) {
            boolean breaks = this.brickBreaks();
            this.crumbs(breaks ? 6 : 3, breaks);
            if (breaks) {
               this.carried = ItemStack.EMPTY;
            } else {
               this.hop(hit);
            }

            this.discard();
         } else {
            boolean used = switch (Throwing.kindOf(this.carried)) {
               case EGG -> Throwing.hatch(this, hit, this.carried);
               case BLOCK -> Throwing.place(this, hit, this.carried);
               case BUCKET -> this.pourAt(hit);
               case FIRE, BONEMEAL -> Throwing.useOn(this, hit, this.carried);
               case DRINK -> {
                  if (this.power >= 1.0F && Throwing.rules().drinkBreak) {
                     this.shatter();
                     yield true;
                  } else {
                     yield false;
                  }
               }
               default -> false;
            };
            if (!used) {
               this.drop(false);
            }

            this.discard();
         }
      }
   }

   public boolean isPickable() {
      return !this.isEndless() && this.tickCount > 2;
   }

   public boolean skipAttackInteraction(Entity by) {
      return true;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean isEndless() {
      return this.endless || (Boolean)this.entityData.get(ENDLESS);
   }

   public boolean catchableBy(Player player) {
      return !this.isEndless() && this.isAlive() && (this.getOwner() != player || this.tickCount > 10);
   }

   public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
      if (this.level().isClientSide()) {
         return (InteractionResult)(this.catchableBy(player) ? InteractionResult.SUCCESS : InteractionResult.PASS);
      } else if (Throwing.rules().catchThrows
         && !this.isEndless()
         && !this.carried.isEmpty()
         && !player.isSpectator()
         && (this.getOwner() != player || this.tickCount > 10)) {
         ItemStack stack = this.carried.copy();
         if (!player.getInventory().add(stack)) {
            player.sendOverlayMessage(Component.translatable("holddrop.msg.full_catch"));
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
            this.carried = ItemStack.EMPTY;
            this.discard();
            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private void hook(Entity target, Entity owner) {
      this.entityData.set(HOOK, target.getId());
      this.setDeltaMovement(Vec3.ZERO);
      this.hookTicks = 0;
      this.hookLimit = 40 + (int)(target.distanceTo(owner) * 4.0F);
      this.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0F, 0.8F);
   }

   private void holdOn() {
      Entity target = this.level().getEntity((Integer)this.entityData.get(HOOK));
      if (target != null) {
         this.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ());
      }

      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide()) {
         Entity owner = this.getOwner();
         if (!(target instanceof Mob mob && mob.isAlive() && owner != null && owner.isAlive() && owner.level() == this.level())) {
            this.reelBack(null);
         } else if (mob.isLeashed()) {
            this.reelBack("holddrop.msg.lead_taken");
         } else {
            float far = mob.distanceTo(owner);
            if (far <= 6.0F) {
               Throwing.tie(mob, owner);
               this.carried = ItemStack.EMPTY;
               this.discard();
            } else if (++this.hookTicks <= this.hookLimit && !(far > Throwing.rules().lassoRange + 4.0F)) {
               Vec3 way = new Vec3(owner.getX() - mob.getX(), 0.0, owner.getZ() - mob.getZ());
               Vec3 pull = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(0.55);
               double up = mob.getDeltaMovement().y;
               if (mob.onGround() && (mob.horizontalCollision || owner.getY() > mob.getY() + 1.5)) {
                  up = 0.42;
               }

               mob.setDeltaMovement(pull.x, up, pull.z);
               mob.needsSync = true;
               mob.resetFallDistance();
            } else {
               this.reelBack("holddrop.msg.lead_stuck");
            }
         }
      }
   }

   private void reelBack(String why) {
      if (this.getOwner() instanceof Player player && player.isAlive() && player.level() == this.level()) {
         if (!this.endless && !this.carried.isEmpty()) {
            ItemStack back = this.carried.copy();
            if (!player.getInventory().add(back)) {
               player.drop(back, false, Prediction.SERVER_ONLY);
            }
         }

         this.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 0.8F);
         if (why != null) {
            player.sendOverlayMessage(Component.translatable(why, new Object[]{Throwing.rules().lassoRange}));
         }

         this.carried = ItemStack.EMPTY;
      } else {
         this.drop(false);
      }

      this.discard();
   }

   private void extras(LivingEntity living) {
      if (this.carried.is(Items.MAGMA_BLOCK)) {
         living.igniteForSeconds(2.0F);
      } else if (this.carried.is(Items.WITHER_ROSE)) {
         living.addEffect(new MobEffectInstance(MobEffects.WITHER, 40), this.getOwner());
      } else if (this.carried.getItem() instanceof BucketItem bucket && Loader.get().fluidOf(bucket).is(FluidTags.LAVA)) {
         living.igniteForSeconds(4.0F);
      } else if (this.carried.getItem() instanceof FireChargeItem) {
         living.igniteForSeconds(4.0F);
      }
   }

   private boolean isAnvil() {
      return this.carried.getItem() instanceof BlockItem block && block.getBlock() instanceof AnvilBlock;
   }

   private boolean pourAt(BlockHitResult hit) {
      ItemStack empty = Throwing.pour(this, hit, this.carried);
      if (empty == null) {
         return false;
      } else {
         this.carried = empty;
         this.drop(false);
         return true;
      }
   }

   private void shatter() {
      BlockPos at = this.blockPosition();
      this.level().levelEvent(2002, at, ((PotionContents)this.carried.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)).getColor());
      this.carried = ItemStack.EMPTY;
   }

   private boolean brickBreaks() {
      return Throwing.kindOf(this.carried) == Throwing.Kind.BRICK && Throwing.rules().brickBreak && this.power >= 0.5F;
   }

   private void crumbs(int count, boolean breaks) {
      if (!this.carried.isEmpty() && this.level() instanceof ServerLevel server) {
         server.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, this.carried.getItem()), this.getX(), this.getY() + 0.1, this.getZ(), count, 0.12, 0.12, 0.12, 0.08
         );
         this.level()
            .playSound(
               null,
               this.getX(),
               this.getY(),
               this.getZ(),
               breaks ? SoundEvents.DECORATED_POT_SHATTER : SoundEvents.STONE_HIT,
               SoundSource.NEUTRAL,
               breaks ? 0.8F : 1.0F,
               breaks ? 1.3F : 0.8F
            );
      }
   }

   private void hop(BlockHitResult hit) {
      if (!this.carried.isEmpty() && !this.endless) {
         Vec3 v = this.getDeltaMovement();
         Axis axis = hit.getDirection().getAxis();
         double x = axis == Axis.X ? -v.x * 0.3 : v.x * 0.25;
         double z = axis == Axis.Z ? -v.z * 0.3 : v.z * 0.25;
         Vec3 at = this.position().subtract(v.scale(0.2));
         ItemEntity item = new ItemEntity(this.level(), at.x, at.y + 0.05, at.z, this.carried.copy());
         item.setDeltaMovement(x, 0.22, z);
         item.setDefaultPickUpDelay();
         this.level().addFreshEntity(item);
         this.carried = ItemStack.EMPTY;
      } else {
         this.carried = ItemStack.EMPTY;
      }
   }

   private void drop(boolean bounce) {
      if (!this.carried.isEmpty() && !this.endless) {
         Vec3 v = this.getDeltaMovement();
         Vec3 at = this.position().subtract(v.scale(0.2));
         ItemEntity item = new ItemEntity(this.level(), at.x, at.y, at.z, this.carried.copy());
         item.setDeltaMovement(bounce ? new Vec3(-v.x * 0.15, 0.2, -v.z * 0.15) : Vec3.ZERO);
         item.setDefaultPickUpDelay();
         this.level().addFreshEntity(item);
         this.carried = ItemStack.EMPTY;
      } else {
         this.carried = ItemStack.EMPTY;
      }
   }

   public void addAdditionalSaveData(ValueOutput out) {
      super.addAdditionalSaveData(out);
      if (!this.carried.isEmpty()) {
         out.store("HoldDropItem", ItemStack.CODEC, this.carried);
      }

      out.putFloat("Power", this.power);
      out.putBoolean("Endless", this.endless);
   }

   public void readAdditionalSaveData(ValueInput in) {
      super.readAdditionalSaveData(in);
      this.carried = in.read("HoldDropItem", ItemStack.CODEC).orElse(ItemStack.EMPTY);
      this.power = in.getFloatOr("Power", 1.0F);
      this.endless = in.getBooleanOr("Endless", false);
      this.entityData.set(ENDLESS, this.endless);
   }
}
