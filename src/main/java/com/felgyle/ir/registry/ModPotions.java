package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Registers Levitation potions (brewed with Phantom Eye) and injects Phantom Eye loot drops into
 * Phantoms and Jungle Temple chests.
 */
public final class ModPotions {
	private static final ResourceKey<LootTable> PHANTOM_ENTITY_LOOT = ResourceKey.create(
		Registries.LOOT_TABLE,
		Identifier.withDefaultNamespace("entities/phantom")
	);

	public static final Holder<Potion> LEVITATION = Registry.registerForHolder(
		BuiltInRegistries.POTION,
		IndustrialReNew.id("levitation"),
		new Potion("levitation", new MobEffectInstance(MobEffects.LEVITATION, 1800, 0))
	);

	public static final Holder<Potion> LONG_LEVITATION = Registry.registerForHolder(
		BuiltInRegistries.POTION,
		IndustrialReNew.id("long_levitation"),
		new Potion("levitation", new MobEffectInstance(MobEffects.LEVITATION, 4800, 0))
	);

	private ModPotions() {
	}

	public static void initialize() {
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (!source.isBuiltin()) {
				return;
			}
			if (key.equals(PHANTOM_ENTITY_LOOT)) {
				LootPool.Builder pool = LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.when(LootItemKilledByPlayerCondition.killedByPlayer())
					.add(LootItem.lootTableItem(ModItems.PHANTOM_EYE)
						.when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(
							registries.lookupOrThrow(Registries.ENCHANTMENT),
							0.15F,
							0.05F
						)));
				tableBuilder.withPool(pool);
			} else if (key.equals(BuiltInLootTables.JUNGLE_TEMPLE)) {
				LootPool.Builder pool = LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(ModItems.PHANTOM_EYE)
						.setWeight(28)
						.apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 2))))
					.add(EmptyLootItem.emptyItem().setWeight(72));
				tableBuilder.withPool(pool);
			}
		});
	}
}
