package com.felgyle.ir.gametest;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.holddrop.mc.LootSource;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.trident.LoyalDropsHandler;
import com.felgyle.ir.trident.LoyalExperienceOrb;
import com.felgyle.ir.trident.LoyalItemEntity;
import com.felgyle.ir.trident.WetEntityPredicate;
import com.felgyle.ir.world.entity.PigeonEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Verifies Better Tridents integration: Trident Fragment item & recipe, Trident components
 * (repairable, melee jab animation, extended attack range), boosted Impaling wet predicate,
 * and LoyalItemEntity / LoyalExperienceOrb entities.
 */
public final class BetterTridentsGameTest {
	@GameTest(maxTicks = 20)
	public void tridentComponentsRecipeAndImpaling(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Trident Fragment registered
		if (BuiltInRegistries.ITEM.getKey(ModItems.TRIDENT_FRAGMENT) == null) {
			helper.fail("TRIDENT_FRAGMENT is not registered");
			return;
		}

		// 2. Vanilla Trident has Repairable, extended AttackRange, and STAB SwingAnimation
		ItemStack trident = new ItemStack(Items.TRIDENT);
		Repairable repairable = trident.get(DataComponents.REPAIRABLE);
		if (repairable == null || !repairable.isValidRepairItem(new ItemStack(Items.PRISMARINE_SHARD))
			|| !repairable.isValidRepairItem(new ItemStack(Items.PRISMARINE_CRYSTALS))) {
			helper.fail("Expected Trident to be repairable with Prismarine Shards and Crystals");
			return;
		}
		AttackRange attackRange = trident.get(DataComponents.ATTACK_RANGE);
		if (attackRange == null || Math.abs(attackRange.maxReach() - 3.5F) > 0.01F || Math.abs(attackRange.maxCreativeReach() - 5.0F) > 0.01F) {
			helper.fail("Expected Trident AttackRange (3.5 / 5.0), got: " + attackRange);
			return;
		}
		SwingAnimation anim = trident.get(DataComponents.ATTACK_ANIMATION);
		if (anim == null || anim.type() != SwingAnimationType.STAB || anim.duration() != 18) {
			helper.fail("Expected Trident STAB SwingAnimation(18), got: " + anim);
			return;
		}

		// 3. Trident recipe loaded
		var recipeKey = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id("trident"));
		if (level.getServer().getRecipeManager().byKey(recipeKey).isEmpty()) {
			helper.fail("Expected ir:trident crafting recipe to be loaded");
			return;
		}

		// 4. WetEntityPredicate registered and matches entities in water
		if (!BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE.containsKey(IndustrialReNew.id("is_wet"))) {
			helper.fail("Expected ir:is_wet entity sub-predicate type to be registered");
			return;
		}
		BlockPos waterPos = helper.absolutePos(new BlockPos(1, 2, 1));
		level.setBlockAndUpdate(waterPos, Blocks.WATER.defaultBlockState());
		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.EVENT);
		if (pig == null) {
			helper.fail("Failed to create Pig for wet predicate test");
			return;
		}
		pig.setPos(waterPos.getX() + 0.5, waterPos.getY() + 0.1, waterPos.getZ() + 0.5);
		pig.baseTick();
		if (!WetEntityPredicate.INSTANCE.matches(pig, level, pig.position())) {
			helper.fail("Expected WetEntityPredicate to match Pig standing in water");
			return;
		}
		pig.discard();

		// 5. Impaling enchantment damage effects present
		Enchantment impaling = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.IMPALING).value();
		if (impaling.getEffects(EnchantmentEffectComponents.DAMAGE).isEmpty()) {
			helper.fail("Expected Impaling to retain boosted damage effects");
			return;
		}

		// 6. LoyalItemEntity and LoyalExperienceOrb instantiate cleanly
		Vec3 spawnPos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
		ItemEntity rawItem = new ItemEntity(level, spawnPos.x, spawnPos.y, spawnPos.z, new ItemStack(ModItems.TRIDENT_FRAGMENT));
		LoyalItemEntity loyalItem = new LoyalItemEntity(rawItem, pig, 3);
		if (loyalItem.getType() != ModEntities.LOYAL_ITEM || !loyalItem.getItem().is(ModItems.TRIDENT_FRAGMENT)) {
			helper.fail("Expected LoyalItemEntity to wrap TRIDENT_FRAGMENT");
			return;
		}
		LoyalExperienceOrb loyalOrb = new LoyalExperienceOrb(level, spawnPos, 5, null, 3);
		if (loyalOrb.getType() != ModEntities.LOYAL_EXPERIENCE_ORB || loyalOrb.getValue() != 5) {
			helper.fail("Expected LoyalExperienceOrb with value 5");
			return;
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void mobDeathLootWithoutAndWithLoyalty(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));

		// 1. Null-safety of LootSource and LoyalDropsHandler stacks
		LootSource.push(null);
		if (LootSource.current() != null) {
			helper.fail("Expected LootSource.current() == null after push(null)");
			return;
		}
		LootSource.pop();

		LoyalDropsHandler.pushCapture(level, null);
		if (LoyalDropsHandler.activeCapture() != null) {
			helper.fail("Expected LoyalDropsHandler.activeCapture() == null after pushCapture(level, null)");
			return;
		}
		LoyalDropsHandler.popCapture();

		// 2. Killing a mob with non-Loyalty damage must NOT NPE in dropAllDeathLoot
		Pig plainPig = EntityTypes.PIG.create(level, EntitySpawnReason.EVENT);
		if (plainPig == null) {
			helper.fail("Failed to create Pig");
			return;
		}
		plainPig.setPos(center.x, center.y, center.z);
		level.addFreshEntity(plainPig);
		plainPig.hurtServer(level, level.damageSources().genericKill(), 100.0F);
		if (plainPig.isAlive()) {
			helper.fail("Expected plainPig to die from genericKill");
			return;
		}
		if (LoyalDropsHandler.activeCapture() != null || LootSource.current() != null) {
			helper.fail("Expected clean ThreadLocal stacks after non-Loyalty death");
			return;
		}

		// 3. Exact crash reproducer: killing a Pigeon with a plain (non-Loyalty) ThrownWeapon
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(center.x, center.y, center.z);
		PigeonEntity pigeon = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (pigeon == null) {
			helper.fail("Failed to create PigeonEntity");
			return;
		}
		pigeon.setPos(center.x + 1.0, center.y, center.z);
		level.addFreshEntity(pigeon);
		ThrownWeapon plainSword = new ThrownWeapon(level, player, new ItemStack(Items.DIAMOND_SWORD), 0, 1.0F, false);
		DamageSource plainThrow = level.damageSources().thrown(plainSword, player);
		pigeon.hurtServer(level, plainThrow, 100.0F);
		plainSword.discard();
		if (pigeon.isAlive()) {
			helper.fail("Expected PigeonEntity to die from plain ThrownWeapon");
			return;
		}
		if (LoyalDropsHandler.activeCapture() != null || LootSource.current() != null) {
			helper.fail("Expected clean ThreadLocal stacks after plain ThrownWeapon kill");
			return;
		}

		// 4. Killing a mob with a Loyalty III ThrownWeapon captures drops as LoyalItemEntity
		ItemStack loyalSwordStack = new ItemStack(Items.DIAMOND_SWORD);
		var loyaltyHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOYALTY);
		loyalSwordStack.enchant(loyaltyHolder, 3);
		ThrownWeapon loyalSword = new ThrownWeapon(level, player, loyalSwordStack, 0, 1.0F, false);
		DamageSource loyalThrow = level.damageSources().thrown(loyalSword, player);
		if (LoyalDropsHandler.getLoyaltyLevel(loyalThrow) != 3) {
			helper.fail("Expected getLoyaltyLevel == 3 for Loyalty III ThrownWeapon");
			return;
		}
		Pig loyalPig = EntityTypes.PIG.create(level, EntitySpawnReason.EVENT);
		if (loyalPig == null) {
			helper.fail("Failed to create loyalPig");
			return;
		}
		loyalPig.setPos(center.x, center.y, center.z + 1.0);
		level.addFreshEntity(loyalPig);
		loyalPig.hurtServer(level, loyalThrow, 100.0F);
		loyalSword.discard();
		if (loyalPig.isAlive()) {
			helper.fail("Expected loyalPig to die from Loyalty ThrownWeapon");
			return;
		}
		var loyalItems = level.getEntitiesOfClass(LoyalItemEntity.class, new AABB(center, center).inflate(6.0));
		if (loyalItems.isEmpty()) {
			helper.fail("Expected at least one LoyalItemEntity drop from Loyalty kill");
			return;
		}
		if (LoyalDropsHandler.activeCapture() != null || LootSource.current() != null) {
			helper.fail("Expected clean ThreadLocal stacks after Loyalty kill");
			return;
		}

		helper.succeed();
	}
}
