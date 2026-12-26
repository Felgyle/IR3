package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mixin.TrunkPlacerTypeAccessor;
import com.felgyle.ir.world.level.levelgen.RubberFoliagePlacer;
import com.felgyle.ir.world.level.levelgen.RubberSapTreeDecorator;
import com.felgyle.ir.world.level.levelgen.RubberSequoiaTrunkPlacer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Registers tree worldgen types and the rubber tree grower.
 */
public final class ModWorldgen {
	public static final TrunkPlacerType<RubberSequoiaTrunkPlacer> RUBBER_SEQUOIA_TRUNK_PLACER = Registry.register(
		BuiltInRegistries.TRUNK_PLACER_TYPE,
		IndustrialReNew.id("rubber_sequoia_trunk_placer"),
		TrunkPlacerTypeAccessor.ir$create(RubberSequoiaTrunkPlacer.CODEC)
	);

	public static final FoliagePlacerType<RubberFoliagePlacer> RUBBER_FOLIAGE_PLACER = Registry.register(
		BuiltInRegistries.FOLIAGE_PLACER_TYPE,
		IndustrialReNew.id("rubber_foliage_placer"),
		new FoliagePlacerType<>(RubberFoliagePlacer.CODEC)
	);

	public static final TreeDecoratorType<RubberSapTreeDecorator> RUBBER_SAP_DECORATOR = Registry.register(
		BuiltInRegistries.TREE_DECORATOR_TYPE,
		IndustrialReNew.id("rubber_sap_decorator"),
		new TreeDecoratorType<>(RubberSapTreeDecorator.CODEC)
	);

	public static final ResourceKey<Feature> RUBBER_TREE_FEATURE = ResourceKey.create(
		Registries.FEATURE,
		IndustrialReNew.id("rubber_tree")
	);

	public static final ResourceKey<Feature> MEDIUM_RUBBER_TREE_NW_SE_FEATURE = ResourceKey.create(
		Registries.FEATURE,
		IndustrialReNew.id("medium_rubber_tree_nw_se")
	);

	public static final ResourceKey<Feature> MEDIUM_RUBBER_TREE_NE_SW_FEATURE = ResourceKey.create(
		Registries.FEATURE,
		IndustrialReNew.id("medium_rubber_tree_ne_sw")
	);

	public static final ResourceKey<Feature> MEGA_RUBBER_SPRUCE_FEATURE = ResourceKey.create(
		Registries.FEATURE,
		IndustrialReNew.id("mega_rubber_spruce")
	);

	public static final ResourceKey<Feature> MEGA_RUBBER_PINE_FEATURE = ResourceKey.create(
		Registries.FEATURE,
		IndustrialReNew.id("mega_rubber_pine")
	);

	public static final TreeGrower RUBBER_TREE_GROWER = new TreeGrower(
		"ir_rubber",
		WeightedList.of(RUBBER_TREE_FEATURE),
		WeightedList.of(
			new Weighted<>(MEGA_RUBBER_SPRUCE_FEATURE, 1),
			new Weighted<>(MEGA_RUBBER_PINE_FEATURE, 1)
		),
		WeightedList.of(),
		RUBBER_TREE_FEATURE
	);

	public static final ResourceKey<PlacedFeature> RUBBER_TREES_FREQUENT = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("rubber_trees_frequent")
	);

	public static final ResourceKey<PlacedFeature> RUBBER_TREES_RARE = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("rubber_trees_rare")
	);

	public static final ResourceKey<PlacedFeature> RUBBER_TREES_TAIGA_RARE = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("rubber_trees_taiga_rare")
	);

	public static final ResourceKey<PlacedFeature> PEBBLES_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("pebbles")
	);

	public static final ResourceKey<PlacedFeature> URANIUM_ORE_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("uranium_ore")
	);

	public static final ResourceKey<PlacedFeature> HOLLOW_OAK_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_oak_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_BIRCH_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_birch_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_SPRUCE_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_spruce_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_JUNGLE_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_jungle_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_ACACIA_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_acacia_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_DARK_OAK_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_dark_oak_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_MANGROVE_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_mangrove_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_CHERRY_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_cherry_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_PALE_OAK_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_pale_oak_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_POPLAR_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_poplar_log")
	);
	public static final ResourceKey<PlacedFeature> HOLLOW_RUBBER_LOG_PLACED = ResourceKey.create(
		Registries.PLACED_FEATURE,
		IndustrialReNew.id("hollow_rubber_log")
	);

	private ModWorldgen() {
	}

	public static void initialize() {
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(
				Biomes.SWAMP,
				Biomes.MANGROVE_SWAMP,
				Biomes.JUNGLE,
				Biomes.SPARSE_JUNGLE
			),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			RUBBER_TREES_FREQUENT
		);

		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(
				Biomes.FOREST,
				Biomes.FLOWER_FOREST,
				Biomes.DAPPLED_FOREST
			),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			RUBBER_TREES_RARE
		);

		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(
				Biomes.TAIGA,
				Biomes.OLD_GROWTH_SPRUCE_TAIGA,
				Biomes.OLD_GROWTH_PINE_TAIGA
			),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			RUBBER_TREES_TAIGA_RARE
		);

		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			PEBBLES_PLACED
		);

		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.DAPPLED_FOREST, Biomes.PLAINS),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_OAK_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FOREST, Biomes.FLOWER_FOREST),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_BIRCH_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.SNOWY_TAIGA),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_SPRUCE_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_JUNGLE_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_ACACIA_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.DARK_FOREST),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_DARK_OAK_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.MANGROVE_SWAMP),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_MANGROVE_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.CHERRY_GROVE),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_CHERRY_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.PALE_GARDEN),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_PALE_OAK_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.DAPPLED_FOREST, Biomes.FOREST),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_POPLAR_LOG_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld(),
			GenerationStep.Decoration.UNDERGROUND_ORES,
			URANIUM_ORE_PLACED
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			HOLLOW_RUBBER_LOG_PLACED
		);

		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.DESERT, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.BADLANDS, Biomes.SPARSE_JUNGLE),
			MobCategory.CREATURE,
			ModEntities.GECKO,
			8,
			1,
			3
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE),
			MobCategory.CREATURE,
			ModEntities.TOUCAN,
			10,
			1,
			3
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.BEACH, Biomes.STONY_SHORE, Biomes.SWAMP, Biomes.MANGROVE_SWAMP),
			MobCategory.CREATURE,
			ModEntities.OTTER,
			8,
			1,
			3
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(
				Biomes.FOREST,
				Biomes.FLOWER_FOREST,
				Biomes.BIRCH_FOREST,
				Biomes.OLD_GROWTH_BIRCH_FOREST,
				Biomes.DARK_FOREST,
				Biomes.JUNGLE,
				Biomes.SPARSE_JUNGLE,
				Biomes.PLAINS,
				Biomes.MEADOW
			),
			MobCategory.CREATURE,
			ModEntities.JUMPING_SPIDER,
			9,
			1,
			2
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(
				Biomes.FOREST,
				Biomes.DARK_FOREST,
				Biomes.TAIGA,
				Biomes.OLD_GROWTH_SPRUCE_TAIGA,
				Biomes.OLD_GROWTH_PINE_TAIGA,
				Biomes.SWAMP,
				Biomes.MANGROVE_SWAMP,
				Biomes.JUNGLE
			),
			MobCategory.CREATURE,
			ModEntities.ROLY_POLY,
			9,
			2,
			4
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(
				Biomes.PLAINS,
				Biomes.SUNFLOWER_PLAINS,
				Biomes.MEADOW,
				Biomes.FOREST,
				Biomes.FLOWER_FOREST,
				Biomes.BIRCH_FOREST,
				Biomes.TAIGA
			),
			MobCategory.CREATURE,
			ModEntities.PIGEON,
			10,
			2,
			4
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(
				Biomes.NETHER_WASTES,
				Biomes.CRIMSON_FOREST,
				Biomes.BASALT_DELTAS
			),
			MobCategory.CREATURE,
			ModEntities.CHARRED_PIGEON,
			4,
			1,
			2
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(
				Biomes.FOREST,
				Biomes.DARK_FOREST,
				Biomes.FLOWER_FOREST,
				Biomes.BIRCH_FOREST,
				Biomes.OLD_GROWTH_BIRCH_FOREST,
				Biomes.SWAMP,
				Biomes.MANGROVE_SWAMP,
				Biomes.LUSH_CAVES,
				Biomes.JUNGLE,
				Biomes.MEADOW
			),
			MobCategory.CREATURE,
			ModEntities.SNAIL,
			8,
			1,
			2
		);
	}
}
