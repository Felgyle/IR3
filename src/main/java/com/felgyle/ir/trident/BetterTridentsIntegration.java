package com.felgyle.ir.trident;

import com.felgyle.ir.mixin.EnchantmentBuilderAccessor;
import com.felgyle.ir.registry.ModItems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.entity.EntityTypePredicate;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.enchantment.effects.AddValue;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import com.felgyle.ir.IndustrialReNew;

/**
 * Integrates Better Tridents (100% mechanics & visuals):
 * - Trident Fragment dropped by Elder Guardians + crafting recipe for Trident
 * - Repairing Tridents in an anvil with Prismarine Shards / Crystals
 * - Extended melee reach & spear-like jab attack animation on Tridents
 * - Boosted Impaling applying to any entity in water or rain
 * - Loyalty returning tridents from the void, returning to original inventory slot,
 *   and capturing killed mob drops & XP orbs back to the thrower
 */
public final class BetterTridentsIntegration {
	public static final TagKey<Item> REPAIRS_TRIDENT = TagKey.create(Registries.ITEM, IndustrialReNew.id("repairs_trident"));
	public static final ResourceKey<LootTable> ELDER_GUARDIAN_INJECTION = ResourceKey.create(
		Registries.LOOT_TABLE,
		IndustrialReNew.id("inject/entities/elder_guardian")
	);

	private BetterTridentsIntegration() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE, IndustrialReNew.id("is_wet"), WetEntityPredicate.CODEC);

		// Patch vanilla Trident with repairable tag, spear-like melee jab animation, and extended attack range.
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(
			Items.TRIDENT,
			(builder, registries, item) -> {
				builder.set(
					DataComponents.REPAIRABLE,
					new Repairable(registries.lookupOrThrow(Registries.ITEM).getOrThrow(REPAIRS_TRIDENT))
				);
				builder.set(DataComponents.ATTACK_RANGE, new AttackRange(0.0F, 3.5F, 0.0F, 5.0F, 0.125F, 0.25F));
				builder.set(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 18));
			}
		));

		// Boost Impaling so it applies to both aquatic mobs and any wet entity (in water or rain).
		EnchantmentEvents.MODIFY_WITH_LOOKUP.register((key, builder, source, lookup) -> {
			if (key != Enchantments.IMPALING) {
				return;
			}
			HolderGetter<EntityType<?>> entityTypes = lookup.lookup(Registries.ENTITY_TYPE).orElseThrow();
			((EnchantmentBuilderAccessor) (Object) builder).ir$getEffectsList(EnchantmentEffectComponents.DAMAGE).clear();
			builder.withEffect(
				EnchantmentEffectComponents.DAMAGE,
				new AddValue(LevelBasedValue.perLevel(2.5F)),
				AnyOfCondition.anyOf(
					LootItemEntityPropertyCondition.hasProperties(
						LootContext.EntityTarget.THIS,
						EntityPredicate.Builder.entity()
							.entityType(EntityTypePredicate.of(entityTypes, EntityTypeTags.SENSITIVE_TO_IMPALING))
							.build()
					),
					LootItemEntityPropertyCondition.hasProperties(
						LootContext.EntityTarget.THIS,
						EntityPredicate.Builder.entity()
							.put(WetEntityPredicate.CODEC, WetEntityPredicate.INSTANCE)
					)
				)
			);
		});

		// Inject Trident Fragment drop into Elder Guardian loot table.
		ResourceKey<LootTable> elderGuardianTable = EntityTypes.ELDER_GUARDIAN.getDefaultLootTable().orElseThrow();
		Identifier elderGuardianId = elderGuardianTable.identifier();
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (key.identifier().equals(elderGuardianId)) {
				tableBuilder.withPool(
					LootPool.lootPool()
						.setRolls(ContextIntProviders.exactly(1))
						.add(NestedLootTable.lootTableReference(registries.lookupOrThrow(Registries.LOOT_TABLE).getOrThrow(ELDER_GUARDIAN_INJECTION)))
				);
			}
		});

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> output.accept(ModItems.TRIDENT_FRAGMENT));
	}
}
