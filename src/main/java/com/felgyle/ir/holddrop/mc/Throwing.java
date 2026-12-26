package com.felgyle.ir.holddrop.mc;

import com.mojang.logging.LogUtils;
import com.felgyle.ir.holddrop.Heavy;
import com.felgyle.ir.holddrop.RuleLog;
import com.felgyle.ir.holddrop.Rules;
import com.felgyle.ir.holddrop.ThrowGate;
import com.felgyle.ir.holddrop.WeaponWords;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.Logger;

public final class Throwing {
   private static final Map<UUID, long[]> STATE = new HashMap<>();
   private static Rules rules;
   private static final Set<String> BRICK_IDS = Set.of("minecraft:brick", "minecraft:nether_brick", "minecraft:flint");
   private static final Set<String> BRICK_WORDS = Set.of("brick", "bricks", "pebble", "pebbles");
   private static final List<TagKey<Item>> BRICK_TAGS = Stream.of(
         "c:bricks", "c:ingots/brick", "c:ingots/nether_brick", "forge:ingots/brick", "forge:ingots/nether_brick"
      )
      .map(id -> TagKey.create(Registries.ITEM, Identifier.parse(id)))
      .toList();
   private static final List<TagKey<Item>> WEAPON_TAGS = WeaponWords.tagsMelee()
      .stream()
      .map(id -> TagKey.create(Registries.ITEM, Identifier.parse(id)))
      .toList();
   private static final List<TagKey<Item>> LONG_TAGS = WeaponWords.tagsLong().stream().map(id -> TagKey.create(Registries.ITEM, Identifier.parse(id))).toList();
   private static final List<TagKey<Item>> TOOL_TAGS = Stream.of(WeaponWords.TAGS_PICKAXE, WeaponWords.TAGS_SHOVEL, WeaponWords.TAGS_HOE)
      .flatMap(Collection::stream)
      .map(id -> TagKey.create(Registries.ITEM, Identifier.parse(id)))
      .toList();
   static final float TIE_NOW = 9.0F;
   static final float TIE_PULLED = 6.0F;

   private Throwing() {
   }

   public static boolean throwsOnUse(ItemStack stack) {
      Throwing.Kind kind = kindOf(stack);
      return kind == Throwing.Kind.SPLASH || kind == Throwing.Kind.XP || kind == Throwing.Kind.VANILLA;
   }

   public static Rules rules() {
      if (rules == null) {
         rules = new Rules(Loader.get().configDir());
      }

      return rules.fresh();
   }

   public static void useWorld(MinecraftServer server) {
      Logger logger = LogUtils.getLogger();
      Rules.log = line -> logger.warn("[Hold Drop to Throw KKP] {}", line);
      RuleLog.closeAll();
      rules = server == null
         ? null
         : new Rules(
            server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve("hold_drop_to_throw_kkp-server.toml"),
            Loader.get().configDir().resolve("hold_drop_to_throw_kkp-server.toml")
         );
   }

   public static Throwing.Kind kindOf(ItemStack stack) {
      if (stack.getItem() instanceof SpawnEggItem) {
         return Throwing.Kind.EGG;
      } else if (stack.getItem() instanceof ThrowablePotionItem) {
         return Throwing.Kind.SPLASH;
      } else if (stack.getItem() instanceof ExperienceBottleItem) {
         return Throwing.Kind.XP;
      } else if (stack.getItem() instanceof SnowballItem || stack.getItem() instanceof EggItem || stack.getItem() instanceof EnderpearlItem) {
         return Throwing.Kind.VANILLA;
      } else if (stack.getItem() instanceof TridentItem) {
         return Throwing.Kind.TRIDENT;
      } else if (stack.getItem() instanceof ArrowItem) {
         return Throwing.Kind.ARROW;
      } else if (stack.getItem() instanceof FireChargeItem) {
         return Throwing.Kind.FIRE;
      } else if (stack.getItem() instanceof BoneMealItem) {
         return Throwing.Kind.BONEMEAL;
      } else if (stack.getItem() instanceof LeadItem) {
         return Throwing.Kind.LEAD;
      } else if (isDrink(stack)) {
         return Throwing.Kind.DRINK;
      } else if (stack.getItem() instanceof BucketItem bucket && Loader.get().fluidOf(bucket) != Fluids.EMPTY) {
         return Throwing.Kind.BUCKET;
      } else if (stack.getItem() instanceof BlockItem) {
         return Throwing.Kind.BLOCK;
      } else if (handDamage(stack) <= 0.0 && isBrick(stack)) {
         return Throwing.Kind.BRICK;
      } else {
         return !(handDamage(stack) > 0.0) && !weaponByLook(stack) ? Throwing.Kind.ITEM : Throwing.Kind.WEAPON;
      }
   }

   static boolean isBrick(ItemStack stack) {
      String id = idOf(stack);
      if (BRICK_IDS.contains(id)) {
         return true;
      } else {
         for (TagKey<Item> tag : BRICK_TAGS) {
            if (stack.is(tag)) {
               return true;
            }
         }

         for (String word : id.substring(id.indexOf(58) + 1).split("[_/]")) {
            if (BRICK_WORDS.contains(word)) {
               return true;
            }
         }

         return false;
      }
   }

   static boolean weaponByLook(ItemStack stack) {
      if (!stack.isEmpty() && !stack.has(DataComponents.FOOD)) {
         for (TagKey<Item> tag : WEAPON_TAGS) {
            if (stack.is(tag)) {
               return true;
            }
         }

         return WeaponWords.of(idOf(stack)).weapon();
      } else {
         return false;
      }
   }

   public static String idOf(ItemStack stack) {
      Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
      return id == null ? "" : id.toString();
   }

   public static boolean isLong(ItemStack stack, List<String> longList, List<String> notLongList) {
      if (stack.isEmpty()) {
         return false;
      } else {
         String id = idOf(stack);
         if (notLongList.contains(id)) {
            return false;
         } else if (longList.contains(id) || stack.getItem() instanceof TridentItem) {
            return true;
         } else if (!stack.has(DataComponents.KINETIC_WEAPON) && !stack.has(DataComponents.PIERCING_WEAPON)) {
            for (TagKey<Item> tag : LONG_TAGS) {
               if (stack.is(tag)) {
                  return true;
               }
            }

            return !stack.has(DataComponents.FOOD) && WeaponWords.of(id).isLong();
         } else {
            return true;
         }
      }
   }

   static boolean longFlight(ItemStack stack) {
      Rules now = rules();
      return now.longWeaponFlight && isLong(stack, now.list("longWeapons"), now.list("notLongWeapons"));
   }

   public static boolean riptide(Level level, ItemStack stack) {
      return level != null && kindOf(stack) == Throwing.Kind.TRIDENT && enchant(level, Enchantments.RIPTIDE, stack) > 0;
   }

   public static boolean heavy(ItemStack stack, Function<String, List<String>> lists) {
      return !stack.isEmpty() && Heavy.of(idOf(stack), kindKey(stack, lists), lists, HeavyFacts.of(stack)).heavy();
   }

   public static boolean needsFreeHand(Player player, ItemStack held, boolean ruleOn, Function<String, List<String>> lists) {
      return ruleOn && !player.getOffhandItem().isEmpty() && heavy(held, lists);
   }

   public static boolean mayThrow(ItemStack stack) {
      return ThrowGate.closedBy(idOf(stack), kindKey(stack, rules()::list), rules()::list) == null;
   }

   public static String kindKey(ItemStack stack, Function<String, List<String>> lists) {
      Throwing.Kind kind = kindOf(stack);
      boolean isLong = kind == Throwing.Kind.WEAPON && isLong(stack, lists.apply("longWeapons"), lists.apply("notLongWeapons"));
      String id = idOf(stack);
      boolean tool = (kind == Throwing.Kind.WEAPON || kind == Throwing.Kind.ITEM) && !isLong && isTool(stack, id);
      return ThrowGate.kindKey(kind.name(), WeaponWords.of(id).name(), tool, isLong);
   }

   static boolean isTool(ItemStack stack, String id) {
      if (WeaponWords.tool(id) != WeaponWords.Tool.NONE) {
         return true;
      } else {
         WeaponWords.Shape shape = WeaponWords.of(id);
         if (shape != WeaponWords.Shape.SPEAR && shape != WeaponWords.Shape.BLUNT && shape != WeaponWords.Shape.BLADE) {
            for (TagKey<Item> tag : TOOL_TAGS) {
               if (stack.is(tag)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   static boolean onHead(Entity target, Vec3 at) {
      if (target instanceof LivingEntity && at != null && rules().headHits) {
         double h = target.getBbHeight();
         return h >= 0.4 && at.y >= target.getY() + h * 0.75;
      } else {
         return false;
      }
   }

   static float headFactor() {
      return 1.0F + rules().headBonus / 100.0F;
   }

   static void headHit(LivingEntity living, Vec3 at) {
      if (living.level() instanceof ServerLevel level) {
         level.playSound(null, living.getX(), living.getEyeY(), living.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.2F);
         level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.15, 0.15, 0.15, 0.3);
      }

      Stun.start(living);
   }

   static String lassoCheck(Entity target, Entity owner) {
      if (!(target instanceof Mob mob && owner instanceof ServerPlayer player && player.level() == mob.level())) {
         return "holddrop.msg.lead_no";
      } else if (mob.isLeashed()) {
         return "holddrop.msg.lead_taken";
      } else if (!mob.canBeLeashed() || Loader.get().interactRefused(player, mob)) {
         return "holddrop.msg.lead_no";
      } else {
         return mob.distanceTo(player) > rules().lassoRange + 0.5F ? "holddrop.msg.lead_far" : null;
      }
   }

   static void tie(Mob mob, Entity owner) {
      mob.setLeashedTo(owner, true);
      mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.LEAD_TIED, SoundSource.NEUTRAL, 1.0F, 1.0F);
   }

   static boolean isFeed(Entity target, ItemStack stack) {
      return rules().feedAnimals && target instanceof Animal animal && (animal.isFood(stack) || tames(animal, stack));
   }

   private static boolean tames(Animal animal, ItemStack stack) {
      if (!(animal instanceof TamableAnimal pet && !pet.isTame())) {
         return false;
      } else if (animal instanceof Wolf wolf) {
         return stack.is(Items.BONE) && !wolf.isAngry();
      } else if (animal instanceof Cat) {
         return stack.is(Items.COD) || stack.is(Items.SALMON);
      } else {
         return !(animal instanceof Parrot)
            ? false
            : stack.is(Items.WHEAT_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.BEETROOT_SEEDS);
      }
   }

   static boolean feed(Entity target, Entity owner, ItemStack stack) {
      if (!(target instanceof Animal animal && owner instanceof ServerPlayer player)) {
         return false;
      } else if (tames(animal, stack)) {
         TamableAnimal pet = (TamableAnimal)animal;
         int odds = animal instanceof Parrot ? 10 : 3;
         if (animal.getRandom().nextInt(odds) == 0 && !Loader.get().tameRefused(animal, player)) {
            pet.tame(player);
            pet.getNavigation().stop();
            pet.setTarget(null);
            pet.setOrderedToSit(true);
            animal.level().broadcastEntityEvent(animal, (byte)7);
         } else {
            animal.level().broadcastEntityEvent(animal, (byte)6);
         }

         return true;
      } else if (!animal.isFood(stack)) {
         return false;
      } else {
         int age = animal.getAge();
         if (animal.isBaby()) {
            animal.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-age), true);
            return true;
         } else if (age == 0 && animal.canFallInLove()) {
            animal.setInLove(player);
            return true;
         } else if (animal.getHealth() < animal.getMaxHealth() && stack.has(DataComponents.FOOD)) {
            FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
            animal.heal(food == null ? 1.0F : food.nutrition());
            return true;
         } else {
            return false;
         }
      }
   }

   static boolean isDrink(ItemStack stack) {
      return stack.getItem() instanceof PotionItem
         ? true
         : stack.getUseAnimation() == ItemUseAnimation.DRINK && Loader.get().remainder(stack).is(Items.GLASS_BOTTLE);
   }

   static double handDamage(ItemStack stack) {
      double add = 0.0;
      ItemAttributeModifiers modifiers = Loader.get() != null
         ? Loader.get().modifiers(stack)
         : (ItemAttributeModifiers)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

      for (Entry entry : modifiers.modifiers()) {
         if (entry.attribute().is(Attributes.ATTACK_DAMAGE) && entry.slot().test(EquipmentSlot.MAINHAND) && entry.modifier().operation() == Operation.ADD_VALUE
            )
          {
            add += entry.modifier().amount();
         }
      }

      return add;
   }

   static float damage(ItemStack stack, Entity target, float power, Entity owner) {
      double hit = 1.0 + handDamage(stack);
      if (rules().enchantEffects) {
         if (target instanceof LivingEntity living && living.level() instanceof ServerLevel server) {
            hit = EnchantmentHelper.modifyDamage(server, stack, living, living.damageSources().generic(), (float)hit);
         }

         if (owner instanceof LivingEntity thrower) {
            MobEffectInstance strength = thrower.getEffect(MobEffects.STRENGTH);
            MobEffectInstance weakness = thrower.getEffect(MobEffects.WEAKNESS);
            hit += strength == null ? 0.0 : 3.0 * (strength.getAmplifier() + 1);
            hit -= weakness == null ? 0.0 : 4.0 * (weakness.getAmplifier() + 1);
         }
      }

      double factor = rules().damagePercent / 100.0 * (0.5 + 0.5 * Mth.clamp(power, 0.0F, 1.0F));
      return (float)Math.max(1.0, hit * factor);
   }

   static float thingDamage(ItemStack stack, float power) {
      if (kindOf(stack) == Throwing.Kind.BRICK) {
         return (float)(rules().brickDamage * (0.5 + 0.5 * Mth.clamp(power, 0.0F, 1.0F)) * rules().damagePercent / 100.0);
      } else if (stack.has(DataComponents.FOOD)) {
         return 0.0F;
      } else {
         double hit = 0.5 + 0.5 * Mth.clamp(power, 0.0F, 1.0F);
         return (float)(hit * rules().damagePercent / 100.0);
      }
   }

   static boolean mayHurt(Entity owner, Entity target, Entity thrown) {
      if (target == owner) {
         return thrown.tickCount > 10;
      } else if (owner != null
         && target instanceof TamableAnimal pet
         && pet.getOwnerReference() != null
         && owner.getUUID().equals(pet.getOwnerReference().getUUID())) {
         return false;
      } else {
         return target instanceof Player && owner instanceof Player
            ? rules().hurtPlayers && !(target.level() instanceof ServerLevel world && !(Boolean)world.getGameRules().get(GameRules.PVP))
            : true;
      }
   }

   public static Vec3 startPoint(Player player) {
      Vec3 eye = player.getEyePosition().subtract(0.0, 0.1, 0.0);
      float yaw = player.getYRot() * (float) (Math.PI / 180.0);
      float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      Vec3 hand = eye.add(-Mth.cos(yaw) * 0.3 * side, -0.15, -Mth.sin(yaw) * 0.3 * side);
      HitResult blocked = player.level().clip(new ClipContext(eye, hand, Block.COLLIDER, Fluid.NONE, player));
      return blocked.getType() == Type.MISS ? hand : eye;
   }

   public static Vec3 aim(Player player, float up) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = Vec3.directionFromRotation(player.getXRot() - up, player.getYRot());
      Vec3 far = eye.add(look.scale(24.0));
      HitResult hit = player.level().clip(new ClipContext(eye, far, Block.COLLIDER, Fluid.NONE, player));
      Vec3 target = hit.getType() == Type.MISS ? far : hit.getLocation();
      Vec3 way = target.subtract(startPoint(player));
      return way.lengthSqr() < 1.0E-4 ? look : way.normalize();
   }

   public static float lift(Throwing.Kind kind) {
      return kind == Throwing.Kind.SPLASH ? 10.0F : (kind == Throwing.Kind.XP ? 20.0F : 0.0F);
   }

   private static void send(Projectile thrown, ServerPlayer player, Throwing.Kind kind, float speed) {
      Vec3 way = aim(player, lift(kind));
      thrown.shoot(way.x, way.y, way.z, speed, 1.0F);
      Vec3 move = player.getDeltaMovement();
      thrown.setDeltaMovement(thrown.getDeltaMovement().add(move.x, player.onGround() ? 0.0 : move.y, move.z));
   }

   public static float speed(Throwing.Kind kind, float power, int rangePercent) {
      return base(kind, power) * Rules.clamp("throwRangePercent", rangePercent) / 100.0F;
   }

   public static float longSpeed(Throwing.Kind kind, float power, int longPercent) {
      return base(kind, power) * Rules.clamp("longRangePercent", longPercent) / 100.0F;
   }

   public static float speedOf(Throwing.Kind kind, float power, boolean longWeapon, int rangePercent, int longPercent, boolean lasso, int lassoRange) {
      if (longWeapon) {
         return longSpeed(kind, power, longPercent);
      } else {
         return kind == Throwing.Kind.LEAD && lasso ? leadSpeed(power, lassoRange) : speed(kind, power, rangePercent);
      }
   }

   public static float leadSpeed(float power, int lassoRange) {
      float full = Math.max(0.6F, Math.min(3.9F, Rules.clamp("lassoRange", lassoRange) / 9.5F));
      return full * (0.5F + 1.0F * power) / 1.5F;
   }

   public static float chargeTicks(int chargeTenths, boolean longWeapon) {
      return Math.max(1, longWeapon ? Math.min(chargeTenths, 5) : chargeTenths) * 2.0F;
   }

   static float longDamage() {
      return rules().longDamagePercent / 100.0F;
   }

   public static boolean pointLeft(ItemStack stack) {
      return stack.has(DataComponents.KINETIC_WEAPON) || stack.is(ItemTags.SPEARS);
   }

   static float base(Throwing.Kind kind, float power) {
      return switch (kind) {
         case WEAPON, TRIDENT, BRICK -> 0.8F + 1.7F * power;
         case ARROW -> 0.8F + 1.4F * power;
         default -> 0.5F + 1.0F * power;
         case SPLASH, XP -> 0.5F + 0.8F * power;
      };
   }

   public static double gravity(Throwing.Kind kind) {
      return switch (kind) {
         case WEAPON, TRIDENT, ARROW, SPLASH, BRICK -> 0.05;
         default -> 0.03;
         case XP -> 0.07;
      };
   }

   static void charge(ServerPlayer player, boolean on) {
      long[] state = STATE.computeIfAbsent(player.getUUID(), id -> new long[]{-1L, -100L});
      state[0] = on ? player.level().getGameTime() : -1L;
      Net.pose(player, on);
      Fuse.charge(player, on);
   }

   static void endCharge(ServerPlayer player) {
      long[] state = STATE.get(player.getUUID());
      if (state != null && state[0] >= 0L) {
         state[0] = -1L;
         Net.pose(player, false);
      }
   }

   static boolean charging(ServerPlayer player) {
      long[] state = STATE.get(player.getUUID());
      return state != null && state[0] >= 0L;
   }

   private static void enter(ServerLevel level, Entity thrown, ServerPlayer player, ItemStack one, int slot, boolean endless) {
      if (!level.addFreshEntity(thrown)) {
         LogUtils.getLogger()
            .warn(
               "Hold Drop to Throw KKP: the world refused a thrown {}; {}",
               idOf(one),
               endless ? "the player still holds it (endless)" : "it went back to the player"
            );
         if (!endless && !ThrownWeapon.give(player.getInventory(), one, slot)) {
            player.getInventory().placeItemBackInInventory(one, Prediction.SERVER_ONLY);
         }
      }
   }

   static void throwFrom(ServerPlayer player, int slot, float asked) {
      long now = player.level().getGameTime();
      long[] state = STATE.computeIfAbsent(player.getUUID(), id -> new long[]{-1L, -100L});
      boolean wasCharging = state[0] >= 0L;
      float earned = wasCharging
         ? Mth.clamp((float)(now - state[0] + 2L) / chargeTicks(rules().chargeTenths, longFlight(player.getMainHandItem())), 0.0F, 1.0F)
         : 0.0F;
      state[0] = -1L;
      Net.pose(player, false);
      if (wasCharging && now - state[1] >= rules().cooldown && !player.isSpectator() && slot == player.getInventory().getSelectedSlot()) {
         ItemStack held = player.getMainHandItem();
         if (!held.isEmpty() && !player.getCooldowns().isOnCooldown(held) && mayThrow(held) && !riptide(player.level(), held)) {
            if (!needsFreeHand(player, held, rules().twoHandHeavy, rules()::list)) {
               boolean endless = player.getAbilities().instabuild || rules().endless && RuleSync.mayChange(player);
               boolean entityEndless = endless && !(player.getAbilities().instabuild && rules().creativeKeepThrown);
               if (endless || Loader.get().mayDrop(held, player)) {
                  float power = Mth.clamp(Math.min(asked, earned), 0.0F, 1.0F);
                  state[1] = now;
                  Throwing.Kind kind = kindOf(held);
                  ItemStack one;
                  if (endless) {
                     one = held.copy();
                     one.setCount(1);
                  } else {
                     one = player.getInventory().removeFromSelected(false);
                  }

                  if (!one.isEmpty()) {
                     ServerLevel level = player.level();
                     Vec3 from = startPoint(player);
                     float speed = speedOf(kind, power, longFlight(one), rules().throwRangePercent, rules().longRangePercent, rules().lasso, rules().lassoRange);
                     float pitch = 0.9F + level.getRandom().nextFloat() * 0.2F;
                     switch (kind) {
                        case WEAPON:
                           ThrownWeapon weapon = new ThrownWeapon(level, player, one, slot, power, entityEndless);
                           weapon.setLong(longFlight(one));
                           weapon.setPos(from.x, from.y, from.z);
                           send(weapon, player, kind, speed);
                           weapon.setCritArrow(power >= 1.0F);
                           if (rules().enchantEffects && enchant(level, Enchantments.FIRE_ASPECT, one) > 0) {
                              weapon.igniteForSeconds(100.0F);
                           }

                           enter(level, weapon, player, one, slot, endless);
                           level.playSound(null, player, (SoundEvent)SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8F + 0.4F * power, pitch);
                           break;
                        case TRIDENT:
                           if (!endless) {
                              one.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                              if (one.isEmpty()) {
                                 return;
                              }
                           }

                           ThrownTrident trident = new ThrownTrident(level, player, one);
                           trident.setAttached(com.felgyle.ir.registry.ModAttachments.TRIDENT_SLOT, slot);
                           trident.setPos(from.x, from.y, from.z);
                           send(trident, player, kind, speed);
                           trident.pickup = entityEndless ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
                           enter(level, trident, player, one, slot, endless);
                           level.playSound(null, player, (SoundEvent)SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
                           break;
                        case ARROW:
                           AbstractArrow arrow = ((ArrowItem)one.getItem()).createArrow(level, one, player, null);
                           arrow.setPos(from.x, from.y, from.z);
                           send(arrow, player, kind, speed);
                           arrow.setBaseDamage(2.0 * rules().damagePercent / 100.0 * 100.0 / rules().throwRangePercent);
                           arrow.pickup = entityEndless ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
                           enter(level, arrow, player, one, slot, endless);
                           level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.6F, 0.6F * pitch);
                           break;
                        case BLOCK:
                        case EGG:
                        case BUCKET:
                        default:
                           if (Fuse.thrown(player, level, one, from, speed)) {
                              level.playSound(
                                 null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.5F * pitch
                              );
                           } else {
                              ThrownThing thing = new ThrownThing(level, player, one, power, entityEndless);
                              thing.setPos(from.x, from.y, from.z);
                              send(thing, player, kind, speed);
                              enter(level, thing, player, one, slot, endless);
                              level.playSound(
                                 null,
                                 player.getX(),
                                 player.getY(),
                                 player.getZ(),
                                 kind == Throwing.Kind.EGG ? SoundEvents.EGG_THROW : SoundEvents.SNOWBALL_THROW,
                                 SoundSource.PLAYERS,
                                 0.6F,
                                 (kind == Throwing.Kind.BLOCK ? 0.5F : 0.8F) * pitch
                              );
                           }
                           break;
                        case SPLASH:
                           AbstractThrownPotion potion = (AbstractThrownPotion)(one.is(Items.LINGERING_POTION)
                              ? new ThrownLingeringPotion(level, player, one)
                              : new ThrownSplashPotion(level, player, one));
                           potion.setPos(from.x, from.y, from.z);
                           send(potion, player, kind, speed);
                           enter(level, potion, player, one, slot, endless);
                           level.playSound(
                              null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / pitch
                           );
                           break;
                        case XP:
                           ThrownExperienceBottle bottle = new ThrownExperienceBottle(level, player, one.copyWithCount(1));
                           bottle.setItem(one);
                           bottle.setPos(from.x, from.y, from.z);
                           send(bottle, player, kind, speed);
                           enter(level, bottle, player, one, slot, endless);
                           level.playSound(
                              null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_BOTTLE_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / pitch
                           );
                           break;
                        case VANILLA:
                           ThrowableItemProjectile thrown;
                           if (one.getItem() instanceof SnowballItem) {
                              thrown = new Snowball(level, player, one.copyWithCount(1));
                              level.playSound(
                                 null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / pitch
                              );
                           } else if (one.getItem() instanceof EggItem) {
                              thrown = new ThrownEgg(level, player, one.copyWithCount(1));
                              level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / pitch);
                           } else {
                              thrown = new ThrownEnderpearl(level, player, one.copyWithCount(1));
                              player.getCooldowns().addCooldown(one, 20);
                              level.playSound(
                                 null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / pitch
                              );
                           }

                           thrown.setItem(one);
                           thrown.setPos(from.x, from.y, from.z);
                           send(thrown, player, kind, speed);
                           enter(level, thrown, player, one, slot, endless);
                     }

                     level.playSound(
                        null,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        SoundEvents.PLAYER_ATTACK_NODAMAGE,
                        SoundSource.PLAYERS,
                        0.3F + 0.7F * power,
                        1.3F - 0.4F * power
                     );
                     Net.thrown(player);
                  }
               }
            }
         }
      }
   }

   static boolean place(ThrownThing thrown, BlockHitResult hit, ItemStack stack) {
      if (rules().placeBlocks
         && !stack.isEmpty()
         && stack.getItem() instanceof BlockItem
         && !rules().has("noPlace", idOf(stack))
         && thrown.getOwner() instanceof ServerPlayer player
         && thrown.level() instanceof ServerLevel level
         && player.level() == level) {
         ItemStack one = stack.copy();
         one.setCount(1);
         BlockPlaceContext context = new BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, one, hit);
         BlockPos pos = context.getClickedPos();
         if (context.canPlace() && level.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), one)) {
            InteractionResult result = one.useOn(context);
            return result.consumesAction();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean hatch(ThrownThing thrown, BlockHitResult hit, ItemStack stack) {
      if (!rules().hatchEggs
         || stack.isEmpty()
         || !(stack.getItem() instanceof SpawnEggItem)
         || !(thrown.getOwner() instanceof ServerPlayer player && thrown.level() instanceof ServerLevel level && player.level() == level)) {
         return false;
      } else if (!allowedUse(player, level, hit, stack)) {
         return false;
      } else {
         ItemStack one = stack.copy();
         one.setCount(1);
         one.getItem().useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, one, hit));
         return one.isEmpty();
      }
   }

   static ItemStack pour(ThrownThing thrown, BlockHitResult hit, ItemStack stack) {
      if (!stack.isEmpty()
         && stack.getItem() instanceof BucketItem bucket
         && Loader.get().fluidOf(bucket) != Fluids.EMPTY
         && thrown.getOwner() instanceof ServerPlayer player
         && thrown.level() instanceof ServerLevel level
         && player.level() == level) {
         boolean lava = Loader.get().fluidOf(bucket).is(FluidTags.LAVA);
         if (lava ? !rules().pourLava : !rules().pourWater) {
            return null;
         } else if (!allowedUse(player, level, hit, stack)) {
            return null;
         } else {
            BlockPos at = hit.getBlockPos();
            BlockPos pos = level.getBlockState(at).canBeReplaced() ? at : at.relative(hit.getDirection());
            if (level.mayInteract(player, pos) && Loader.get().pour(bucket, player, level, pos, hit, stack)) {
               if (bucket instanceof MobBucketItem) {
                  bucket.checkExtraContent(player, level, stack, pos);
               }

               ItemStack empty = Loader.get().remainder(stack);
               return empty.isEmpty() ? new ItemStack(Items.BUCKET) : empty;
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   static void splashOn(ThrownThing thrown, LivingEntity target, ItemStack stack) {
      Entity owner = thrown.getOwner();
      PotionContents contents = (PotionContents)stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);

      for (MobEffectInstance effect : contents.getAllEffects()) {
         if (((MobEffect)effect.getEffect().value()).isInstantaneous()) {
            if (thrown.level() instanceof ServerLevel world) {
               ((MobEffect)effect.getEffect().value()).applyInstantaneousEffect(world, thrown, owner, target, effect.getAmplifier(), 1.0);
            }
         } else {
            target.addEffect(new MobEffectInstance(effect), owner);
         }
      }
   }

   static boolean useOn(ThrownThing thrown, BlockHitResult hit, ItemStack stack) {
      if (stack.isEmpty() || !(thrown.getOwner() instanceof ServerPlayer player && thrown.level() instanceof ServerLevel level && player.level() == level)) {
         return false;
      } else if (stack.getItem() instanceof FireChargeItem && !rules().fireCharge) {
         return false;
      } else if (!allowedUse(player, level, hit, stack)) {
         return false;
      } else {
         ItemStack one = stack.copy();
         one.setCount(1);
         return one.getItem().useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, one, hit)).consumesAction();
      }
   }

   static DamageSource thrownBy(Entity thrown, Entity owner, ItemStack item) {
      final ItemStack shown = item.copy();
      Reference<DamageType> kind = thrown.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.THROWN);
      return new DamageSource(kind, thrown, owner) {
         public Component getLocalizedDeathMessage(LivingEntity dead) {
            Entity by = this.getEntity();
            return by == null
               ? Component.translatable("death.attack.holddrop.thrown", new Object[]{dead.getDisplayName(), shown.getDisplayName()})
               : Component.translatable("death.attack.holddrop.thrown.player", new Object[]{dead.getDisplayName(), by.getDisplayName(), shown.getDisplayName()});
         }
      };
   }

   public static int enchant(Level level, ResourceKey<Enchantment> key, ItemStack stack) {
      return level.registryAccess()
         .lookup(Registries.ENCHANTMENT)
         .flatMap(registry -> registry.get(key))
         .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
         .orElse(0);
   }

   public static int lootingLevel(DamageSource source) {
      return source != null && source.getDirectEntity() instanceof ThrownWeapon weapon && rules().enchantEffects
         ? enchant(weapon.level(), Enchantments.LOOTING, weapon.getItem())
         : -1;
   }

   private static boolean allowedUse(ServerPlayer player, ServerLevel level, BlockHitResult hit, ItemStack stack) {
      BlockPos pos = hit.getBlockPos();
      return level.mayInteract(player, pos) && player.mayUseItemAt(pos, hit.getDirection(), stack) ? !Loader.get().useOnBlockRefused(player, pos, hit) : false;
   }

   static BlockHitResult under(Entity target) {
      return new BlockHitResult(target.position(), Direction.UP, target.blockPosition().below(), false);
   }

   public static void loggedOut(UUID player) {
      STATE.remove(player);
   }

   public static enum Kind {
      WEAPON,
      TRIDENT,
      ARROW,
      BLOCK,
      EGG,
      BUCKET,
      SPLASH,
      XP,
      VANILLA,
      FIRE,
      BONEMEAL,
      DRINK,
      LEAD,
      BRICK,
      ITEM;
   }
}
