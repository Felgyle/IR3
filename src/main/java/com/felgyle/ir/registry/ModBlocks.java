package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.block.LetterBlock;
import com.felgyle.ir.mail.block.MailboxBlock;
import com.felgyle.ir.mail.block.PackageBlock;
import com.felgyle.ir.mail.block.PaperBoxBlock;
import com.felgyle.ir.mail.block.PigeonholeBlock;
import com.felgyle.ir.space.BlackHoleBlock;
import com.felgyle.ir.space.SpaceLightBlock;
import com.felgyle.ir.world.level.block.BreakerBlock;
import com.felgyle.ir.world.level.block.BridgerBlock;
import com.felgyle.ir.world.level.block.CrucibleBlock;
import com.felgyle.ir.world.level.block.HollowLogBlock;
import com.felgyle.ir.world.level.block.PebbleBlock;
import com.felgyle.ir.world.level.block.PipeBlock;
import com.felgyle.ir.world.level.block.PlacerBlock;
import com.felgyle.ir.world.level.block.RubberLeafCarpetBlock;
import com.felgyle.ir.world.level.block.RubberLeavesBlock;
import com.felgyle.ir.world.level.block.RubberSapLogBlock;
import com.felgyle.ir.world.level.block.RubberSaplingBlock;
import com.felgyle.ir.world.level.block.SewingTableBlock;
import com.felgyle.ir.world.level.block.SpigotBlock;
import java.util.function.Function;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.item.v1.BlockTransformerEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registers all rubber tree blocks, wood types, flammability, and axe-stripping rules.
 */
public final class ModBlocks {
	public static final BlockSetType RUBBER_BLOCK_SET_TYPE = BlockSetTypeBuilder.copyOf(BlockSetType.OAK)
		.register(IndustrialReNew.id("rubber"));
	public static final WoodType RUBBER_WOOD_TYPE = WoodTypeBuilder.copyOf(WoodType.OAK)
		.register(IndustrialReNew.id("rubber"), RUBBER_BLOCK_SET_TYPE);

	public static final Block RUBBER_PLANKS = register(
		"rubber_planks",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F, 3.0F)
			.sound(SoundType.WOOD)
			.ignitedByLava()
	);

	public static final Block RUBBER_LOG = register(
		"rubber_log",
		RotatedPillarBlock::new,
		Blocks.logProperties(MapColor.COLOR_BROWN, MapColor.COLOR_BROWN, SoundType.WOOD)
	);

	public static final Block RUBBER_LOG_SAP = register(
		"rubber_log_sap",
		RubberSapLogBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F)
			.sound(SoundType.WOOD)
			.ignitedByLava()
	);

	public static final Block STRIPPED_RUBBER_LOG = register(
		"stripped_rubber_log",
		RotatedPillarBlock::new,
		Blocks.logProperties(MapColor.WOOD, MapColor.WOOD, SoundType.WOOD)
	);

	public static final Block RUBBER_WOOD = register(
		"rubber_wood",
		RotatedPillarBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F)
			.sound(SoundType.WOOD)
			.ignitedByLava()
	);

	public static final Block STRIPPED_RUBBER_WOOD = register(
		"stripped_rubber_wood",
		RotatedPillarBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F)
			.sound(SoundType.WOOD)
			.ignitedByLava()
	);

	public static final Block RUBBER_STAIRS = register(
		"rubber_stairs",
		properties -> new StairBlock(RUBBER_PLANKS.defaultBlockState(), properties),
		BlockBehaviour.Properties.ofFullCopy(RUBBER_PLANKS)
	);

	public static final Block RUBBER_SLAB = register(
		"rubber_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(RUBBER_PLANKS)
	);

	public static final Block RUBBER_FENCE = register(
		"rubber_fence",
		FenceBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(RUBBER_PLANKS.defaultMapColor())
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F, 3.0F)
			.sound(SoundType.WOOD)
			.ignitedByLava()
	);

	public static final Block RUBBER_FENCE_GATE = register(
		"rubber_fence_gate",
		properties -> new FenceGateBlock(RUBBER_WOOD_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(RUBBER_PLANKS.defaultMapColor())
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F, 3.0F)
			.ignitedByLava()
	);

	public static final Block RUBBER_DOOR = register(
		"rubber_door",
		properties -> new DoorBlock(RUBBER_BLOCK_SET_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(RUBBER_PLANKS.defaultMapColor())
			.instrument(NoteBlockInstrument.BASS)
			.strength(3.0F)
			.noOcclusion()
			.ignitedByLava()
			.pushReaction(PushReaction.POPPED)
	);

	public static final Block RUBBER_TRAPDOOR = register(
		"rubber_trapdoor",
		properties -> new TrapDoorBlock(RUBBER_BLOCK_SET_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(RUBBER_PLANKS.defaultMapColor())
			.instrument(NoteBlockInstrument.BASS)
			.strength(3.0F)
			.noOcclusion()
			.isValidSpawn(Blocks::never)
			.ignitedByLava()
	);

	public static final Block RUBBER_PRESSURE_PLATE = register(
		"rubber_pressure_plate",
		properties -> new PressurePlateBlock(RUBBER_BLOCK_SET_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(RUBBER_PLANKS.defaultMapColor())
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.noCollision()
			.strength(0.5F)
			.ignitedByLava()
			.pushReaction(PushReaction.POPPED)
	);

	public static final Block RUBBER_BUTTON = register(
		"rubber_button",
		properties -> new ButtonBlock(RUBBER_BLOCK_SET_TYPE, 30, properties),
		Blocks.buttonProperties()
	);

	public static final Block RUBBER_LEAVES = register(
		"rubber_leaves",
		properties -> new RubberLeavesBlock(0.02F, ModParticles.RUBBER_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
		Blocks.leavesProperties(SoundType.GRASS)
	);

	public static final Block RUBBER_SAPLING = register(
		"rubber_sapling",
		properties -> new RubberSaplingBlock(ModWorldgen.RUBBER_TREE_GROWER, properties),
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.PLANT)
			.noCollision()
			.randomTicks()
			.instabreak()
			.sound(SoundType.GRASS)
			.pushReaction(PushReaction.POPPED)
	);

	public static final Block POTTED_RUBBER_SAPLING = register(
		"potted_rubber_sapling",
		properties -> new FlowerPotBlock(RUBBER_SAPLING, properties),
		Blocks.flowerPotProperties()
	);

	public static final Block RUBBER_LEAF_CARPET = registerLeafCarpet("rubber_leaf_carpet", MapColor.PLANT, () -> ModBlocks.WILTED_RUBBER_LEAF_CARPET);

	public static final Block PLACER = register(
		"placer",
		PlacerBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.5F)
	);

	public static final Block BREAKER = register(
		"breaker",
		BreakerBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.5F)
	);

	public static final Block BRIDGER = register(
		"bridger",
		BridgerBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.5F)
			.lightLevel(state -> state.getValue(BridgerBlock.ACTIVE) ? 7 : 0)
	);

	public static final Block WHITE_REDSTONE_LAMP = registerLamp("white_redstone_lamp", MapColor.SNOW);
	public static final Block LIGHT_GRAY_REDSTONE_LAMP = registerLamp("light_gray_redstone_lamp", MapColor.COLOR_LIGHT_GRAY);
	public static final Block GRAY_REDSTONE_LAMP = registerLamp("gray_redstone_lamp", MapColor.COLOR_GRAY);
	public static final Block BLACK_REDSTONE_LAMP = registerLamp("black_redstone_lamp", MapColor.COLOR_BLACK);
	public static final Block BROWN_REDSTONE_LAMP = registerLamp("brown_redstone_lamp", MapColor.COLOR_BROWN);
	public static final Block RED_REDSTONE_LAMP = registerLamp("red_redstone_lamp", MapColor.COLOR_RED);
	public static final Block ORANGE_REDSTONE_LAMP = registerLamp("orange_redstone_lamp", MapColor.COLOR_ORANGE);
	public static final Block YELLOW_REDSTONE_LAMP = registerLamp("yellow_redstone_lamp", MapColor.COLOR_YELLOW);
	public static final Block LIME_REDSTONE_LAMP = registerLamp("lime_redstone_lamp", MapColor.COLOR_LIGHT_GREEN);
	public static final Block GREEN_REDSTONE_LAMP = registerLamp("green_redstone_lamp", MapColor.COLOR_GREEN);
	public static final Block CYAN_REDSTONE_LAMP = registerLamp("cyan_redstone_lamp", MapColor.COLOR_CYAN);
	public static final Block LIGHT_BLUE_REDSTONE_LAMP = registerLamp("light_blue_redstone_lamp", MapColor.COLOR_LIGHT_BLUE);
	public static final Block BLUE_REDSTONE_LAMP = registerLamp("blue_redstone_lamp", MapColor.COLOR_BLUE);
	public static final Block PURPLE_REDSTONE_LAMP = registerLamp("purple_redstone_lamp", MapColor.COLOR_PURPLE);
	public static final Block MAGENTA_REDSTONE_LAMP = registerLamp("magenta_redstone_lamp", MapColor.COLOR_MAGENTA);
	public static final Block PINK_REDSTONE_LAMP = registerLamp("pink_redstone_lamp", MapColor.COLOR_PINK);
	public static final Block SOUL_LAMP = registerLamp("soul_lamp", MapColor.COLOR_CYAN);
	public static final Block END_STONE_BRICK_LAMP = registerLamp("end_stone_brick_lamp", MapColor.SAND);
	public static final Block NETHER_BRICK_LAMP = registerLamp("nether_brick_lamp", MapColor.NETHER);

	private static Block registerLamp(final String name, final MapColor mapColor) {
		return register(
			name,
			RedstoneLampBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_LAMP).mapColor(mapColor)
		);
	}

	public static final Block SILICONE_BLOCK = register(
		"silicone_block",
		HalfTransparentBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_YELLOW)
			.instabreak()
			.noOcclusion()
			.speedFactor(0.4F)
			.jumpFactor(0.5F)
			.sound(SoundType.HONEY_BLOCK)
	);

	public static final Block RUBBER_SIGN = register(
		"rubber_sign",
		properties -> new StandingSignBlock(RUBBER_WOOD_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.noCollision()
			.strength(1.0F)
			.ignitedByLava()
	);

	public static final Block RUBBER_WALL_SIGN = register(
		"rubber_wall_sign",
		properties -> new WallSignBlock(RUBBER_WOOD_TYPE, properties),
		BlockBehaviour.Properties.of()
			.overrideLootTable(RUBBER_SIGN.getLootTable())
			.overrideDescription(RUBBER_SIGN.getDescriptionId())
			.mapColor(MapColor.WOOD)
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.noCollision()
			.strength(1.0F)
			.ignitedByLava()
	);

	public static final Block RUBBER_HANGING_SIGN = register(
		"rubber_hanging_sign",
		properties -> new CeilingHangingSignBlock(RUBBER_WOOD_TYPE, properties),
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.noCollision()
			.strength(1.0F)
			.ignitedByLava()
	);

	public static final Block RUBBER_WALL_HANGING_SIGN = register(
		"rubber_wall_hanging_sign",
		properties -> new WallHangingSignBlock(RUBBER_WOOD_TYPE, properties),
		BlockBehaviour.Properties.of()
			.overrideLootTable(RUBBER_HANGING_SIGN.getLootTable())
			.overrideDescription(RUBBER_HANGING_SIGN.getDescriptionId())
			.mapColor(MapColor.WOOD)
			.forceSolidOn()
			.instrument(NoteBlockInstrument.BASS)
			.noCollision()
			.strength(1.0F)
			.ignitedByLava()
	);

	public static final Block WILTED_RUBBER_LEAF_CARPET = registerLeafCarpet("wilted_rubber_leaf_carpet", MapColor.COLOR_GREEN, () -> ModBlocks.YELLOWED_RUBBER_LEAF_CARPET);
	public static final Block YELLOWED_RUBBER_LEAF_CARPET = registerLeafCarpet("yellowed_rubber_leaf_carpet", MapColor.COLOR_YELLOW, () -> ModBlocks.DRIED_RUBBER_LEAF_CARPET);
	public static final Block DRIED_RUBBER_LEAF_CARPET = registerLeafCarpet("dried_rubber_leaf_carpet", MapColor.COLOR_BROWN, () -> ModBlocks.SILVER_RUBBER_LEAF_CARPET);
	public static final Block SILVER_RUBBER_LEAF_CARPET = registerLeafCarpet("silver_rubber_leaf_carpet", MapColor.COLOR_LIGHT_GRAY, null);

	public static final Block BRASS_BLOCK = registerMetalBlock("brass_block", MapColor.GOLD);
	public static final Block BRONZE_BLOCK = registerMetalBlock("bronze_block", MapColor.TERRACOTTA_ORANGE);
	public static final Block BRONZE_DUST_BLOCK = registerDustBlock("bronze_dust_block", MapColor.TERRACOTTA_ORANGE);

	public static final Block SILVER_ORE = registerOreBlock("silver_ore", MapColor.STONE, 3.0F, SoundType.STONE);
	public static final Block DEEPSLATE_SILVER_ORE = registerOreBlock("deepslate_silver_ore", MapColor.DEEPSLATE, 4.5F, SoundType.DEEPSLATE);
	public static final Block NETHER_SILVER_ORE = registerOreBlock("nether_silver_ore", MapColor.NETHER, 3.0F, SoundType.NETHER_ORE);
	public static final Block RAW_SILVER_BLOCK = register(
		"raw_silver_block",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(5.0F, 6.0F)
	);
	public static final Block SILVER_BLOCK = registerMetalBlock("silver_block", MapColor.METAL);
	public static final Block SILVER_DUST_BLOCK = registerDustBlock("silver_dust_block", MapColor.COLOR_LIGHT_GRAY);

	public static final Block TIN_ORE = registerOreBlock("tin_ore", MapColor.STONE, 3.0F, SoundType.STONE);
	public static final Block DEEPSLATE_TIN_ORE = registerOreBlock("deepslate_tin_ore", MapColor.DEEPSLATE, 4.5F, SoundType.DEEPSLATE);
	public static final Block TIN_BLOCK = registerMetalBlock("tin_block", MapColor.COLOR_LIGHT_GRAY);
	public static final Block TIN_DUST_BLOCK = registerDustBlock("tin_dust_block", MapColor.COLOR_LIGHT_GRAY);

	public static final Block COPPER_PIPE = register(
		"copper_pipe",
		PipeBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 4.0F)
			.sound(SoundType.COPPER)
			.noOcclusion()
	);
	public static final Block BRASS_PIPE = register(
		"brass_pipe",
		PipeBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 5.0F)
			.sound(SoundType.METAL)
			.noOcclusion()
	);
	public static final Block COPPER_SPIGOT = register(
		"copper_spigot",
		SpigotBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 4.0F)
			.sound(SoundType.COPPER)
			.noOcclusion()
	);
	public static final Block BRASS_SPIGOT = register(
		"brass_spigot",
		SpigotBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 5.0F)
			.sound(SoundType.METAL)
			.noOcclusion()
	);
	public static final Block CRUCIBLE = register(
		"crucible",
		CrucibleBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 6.0F)
			.sound(SoundType.METAL)
			.noOcclusion()
			.lightLevel(state -> state.getValue(CrucibleBlock.CONTENT).lightLevel())
	);
	public static final Block SEWING_TABLE = register(
		"sewing_table",
		SewingTableBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.5F)
			.sound(SoundType.WOOD)
			.noOcclusion()
			.ignitedByLava()
	);

	public static final Block PEBBLE = register(
		"pebble",
		props -> new PebbleBlock(props, PebbleBlock.SHAPE_SMALL, PebbleBlock.SHAPE_SMALL),
		pebbleProperties()
	);

	public static final Block THICK_PEBBLE = register(
		"thick_pebble",
		props -> new PebbleBlock(props, PebbleBlock.SHAPE_THICK, PebbleBlock.SHAPE_THICK),
		pebbleProperties()
	);

	public static final Block FLAT_PEBBLE = register(
		"flat_pebble",
		props -> new PebbleBlock(props, PebbleBlock.SHAPE_FLAT_NS, PebbleBlock.SHAPE_FLAT_NS),
		pebbleProperties()
	);

	public static final Block ELONGATED_PEBBLE = register(
		"elongated_pebble",
		props -> new PebbleBlock(props, PebbleBlock.SHAPE_ELONGATED_NS, PebbleBlock.SHAPE_ELONGATED_EW),
		pebbleProperties()
	);

	public static final Block HOLLOW_OAK_LOG = registerHollowLog("hollow_oak_log", MapColor.PODZOL);
	public static final Block HOLLOW_BIRCH_LOG = registerHollowLog("hollow_birch_log", MapColor.QUARTZ);
	public static final Block HOLLOW_SPRUCE_LOG = registerHollowLog("hollow_spruce_log", MapColor.COLOR_BROWN);
	public static final Block HOLLOW_JUNGLE_LOG = registerHollowLog("hollow_jungle_log", MapColor.DIRT);
	public static final Block HOLLOW_ACACIA_LOG = registerHollowLog("hollow_acacia_log", MapColor.STONE);
	public static final Block HOLLOW_DARK_OAK_LOG = registerHollowLog("hollow_dark_oak_log", MapColor.COLOR_BROWN);
	public static final Block HOLLOW_MANGROVE_LOG = registerHollowLog("hollow_mangrove_log", MapColor.PODZOL);
	public static final Block HOLLOW_CHERRY_LOG = registerHollowLog("hollow_cherry_log", MapColor.TERRACOTTA_GRAY);
	public static final Block HOLLOW_PALE_OAK_LOG = registerHollowLog("hollow_pale_oak_log", MapColor.STONE);
	public static final Block HOLLOW_POPLAR_LOG = registerHollowLog("hollow_poplar_log", MapColor.WOOD);
	public static final Block HOLLOW_CRIMSON_STEM = registerHollowNetherStem("hollow_crimson_stem", MapColor.CRIMSON_STEM);
	public static final Block HOLLOW_WARPED_STEM = registerHollowNetherStem("hollow_warped_stem", MapColor.WARPED_STEM);
	public static final Block HOLLOW_RUBBER_LOG = registerHollowLog("hollow_rubber_log", MapColor.COLOR_BROWN);

	public static final Block COBBLESTONE_BRICKS = register(
		"cobblestone_bricks",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 6.0F)
			.sound(SoundType.STONE)
	);

	public static final Block COBBLESTONE_BRICK_STAIRS = register(
		"cobblestone_brick_stairs",
		properties -> new StairBlock(COBBLESTONE_BRICKS.defaultBlockState(), properties),
		BlockBehaviour.Properties.ofFullCopy(COBBLESTONE_BRICKS)
	);

	public static final Block COBBLESTONE_BRICK_SLAB = register(
		"cobblestone_brick_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(COBBLESTONE_BRICKS)
	);

	public static final Block COBBLESTONE_BRICK_WALL = register(
		"cobblestone_brick_wall",
		WallBlock::new,
		BlockBehaviour.Properties.ofFullCopy(COBBLESTONE_BRICKS).forceSolidOn()
	);

	public static final Block MOSSY_COBBLESTONE_BRICKS = register(
		"mossy_cobblestone_bricks",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 6.0F)
			.sound(SoundType.STONE)
	);

	public static final Block MOSSY_COBBLESTONE_BRICK_STAIRS = register(
		"mossy_cobblestone_brick_stairs",
		properties -> new StairBlock(MOSSY_COBBLESTONE_BRICKS.defaultBlockState(), properties),
		BlockBehaviour.Properties.ofFullCopy(MOSSY_COBBLESTONE_BRICKS)
	);

	public static final Block MOSSY_COBBLESTONE_BRICK_SLAB = register(
		"mossy_cobblestone_brick_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(MOSSY_COBBLESTONE_BRICKS)
	);

	public static final Block MOSSY_COBBLESTONE_BRICK_WALL = register(
		"mossy_cobblestone_brick_wall",
		WallBlock::new,
		BlockBehaviour.Properties.ofFullCopy(MOSSY_COBBLESTONE_BRICKS).forceSolidOn()
	);

	public static final Block SOUL_SANDSTONE = register(
		"soul_sandstone",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(0.8F)
			.sound(SoundType.STONE)
	);

	public static final Block SOUL_SANDSTONE_STAIRS = register(
		"soul_sandstone_stairs",
		properties -> new StairBlock(SOUL_SANDSTONE.defaultBlockState(), properties),
		BlockBehaviour.Properties.ofFullCopy(SOUL_SANDSTONE)
	);

	public static final Block SOUL_SANDSTONE_SLAB = register(
		"soul_sandstone_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(SOUL_SANDSTONE)
	);

	public static final Block SOUL_SANDSTONE_WALL = register(
		"soul_sandstone_wall",
		WallBlock::new,
		BlockBehaviour.Properties.ofFullCopy(SOUL_SANDSTONE).forceSolidOn()
	);

	public static final Block CUT_SOUL_SANDSTONE = register(
		"cut_soul_sandstone",
		Block::new,
		BlockBehaviour.Properties.ofFullCopy(SOUL_SANDSTONE)
	);

	public static final Block CUT_SOUL_SANDSTONE_SLAB = register(
		"cut_soul_sandstone_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(CUT_SOUL_SANDSTONE)
	);

	public static final Block CHISELED_SOUL_SANDSTONE = register(
		"chiseled_soul_sandstone",
		Block::new,
		BlockBehaviour.Properties.ofFullCopy(SOUL_SANDSTONE)
	);

	public static final Block SMOOTH_SOUL_SANDSTONE = register(
		"smooth_soul_sandstone",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 6.0F)
			.sound(SoundType.STONE)
	);

	public static final Block SMOOTH_SOUL_SANDSTONE_STAIRS = register(
		"smooth_soul_sandstone_stairs",
		properties -> new StairBlock(SMOOTH_SOUL_SANDSTONE.defaultBlockState(), properties),
		BlockBehaviour.Properties.ofFullCopy(SMOOTH_SOUL_SANDSTONE)
	);

	public static final Block SMOOTH_SOUL_SANDSTONE_SLAB = register(
		"smooth_soul_sandstone_slab",
		SlabBlock::new,
		BlockBehaviour.Properties.ofFullCopy(SMOOTH_SOUL_SANDSTONE)
	);

	private ModBlocks() {
	}

	private static BlockBehaviour.Properties pebbleProperties() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.strength(0.2F, 5.0F)
			.sound(SoundType.STONE)
			.noCollision()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED);
	}

	private static Block registerHollowLog(final String name, final MapColor mapColor) {
		return register(
			name,
			HollowLogBlock::new,
			BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.instrument(NoteBlockInstrument.BASS)
				.strength(2.0F)
				.sound(SoundType.WOOD)
				.noOcclusion()
				.ignitedByLava()
		);
	}

	private static Block registerHollowNetherStem(final String name, final MapColor mapColor) {
		return register(
			name,
			HollowLogBlock::new,
			BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.instrument(NoteBlockInstrument.BASS)
				.strength(2.0F)
				.sound(SoundType.STEM)
				.noOcclusion()
		);
	}

	private static Block registerLeafCarpet(final String name, final MapColor mapColor, final @Nullable Supplier<Block> nextAgingBlock) {
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
			.mapColor(mapColor)
			.replaceable()
			.noCollision()
			.sound(SoundType.LEAF_LITTER)
			.pushReaction(PushReaction.POPPED);
		if (nextAgingBlock != null) {
			properties = properties.randomTicks();
		}
		return register(
			name,
			props -> new RubberLeafCarpetBlock(props, nextAgingBlock),
			properties
		);
	}

	private static Block registerMetalBlock(final String name, final MapColor mapColor) {
		return register(
			name,
			Block::new,
			BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.instrument(NoteBlockInstrument.IRON_XYLOPHONE)
				.requiresCorrectToolForDrops()
				.strength(5.0F, 6.0F)
				.sound(SoundType.METAL)
		);
	}

	private static Block registerOreBlock(final String name, final MapColor mapColor, final float destroyTime, final SoundType sound) {
		return register(
			name,
			Block::new,
			BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.requiresCorrectToolForDrops()
				.strength(destroyTime, 3.0F)
				.sound(sound)
		);
	}

	public static final Block BLACK_HOLE = register(
		"black_hole",
		BlackHoleBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.noCollision()
			.noOcclusion()
			.strength(-1.0F, 3600000.0F)
			.lightLevel(state -> 4)
			.sound(SoundType.GLASS)
	);

	public static final Block[] SPACE_LIGHTS = registerSpaceLights();
	public static final Block SPACE_LIGHT_0 = SPACE_LIGHTS[0];
	public static final Block SPACE_LIGHT_1 = SPACE_LIGHTS[1];
	public static final Block SPACE_LIGHT_2 = SPACE_LIGHTS[2];
	public static final Block SPACE_LIGHT_3 = SPACE_LIGHTS[3];
	public static final Block SPACE_LIGHT_4 = SPACE_LIGHTS[4];
	public static final Block SPACE_LIGHT_5 = SPACE_LIGHTS[5];
	public static final Block SPACE_LIGHT_6 = SPACE_LIGHTS[6];
	public static final Block SPACE_LIGHT_7 = SPACE_LIGHTS[7];
	public static final Block SPACE_LIGHT_8 = SPACE_LIGHTS[8];
	public static final Block SPACE_LIGHT_9 = SPACE_LIGHTS[9];
	public static final Block SPACE_LIGHT_10 = SPACE_LIGHTS[10];
	public static final Block SPACE_LIGHT_11 = SPACE_LIGHTS[11];
	public static final Block SPACE_LIGHT_12 = SPACE_LIGHTS[12];
	public static final Block SPACE_LIGHT_13 = SPACE_LIGHTS[13];
	public static final Block SPACE_LIGHT_14 = SPACE_LIGHTS[14];
	public static final Block SPACE_LIGHT_15 = SPACE_LIGHTS[15];

	private static Block[] registerSpaceLights() {
		Block[] blocks = new Block[16];
		for (int level = 0; level <= 15; level++) {
			final int emission = level;
			blocks[level] = register(
				"space_light_" + level,
				properties -> new SpaceLightBlock(emission, properties),
				BlockBehaviour.Properties.of()
					.replaceable()
					.noCollision()
					.noOcclusion()
					.noLootTable()
					.strength(-1.0F, 3600000.8F)
					.pushReaction(PushReaction.POPPED)
					.lightLevel(state -> emission)
			);
		}
		return blocks;
	}

	public static final Block MAILBOX = register(
		"mailbox",
		MailboxBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.strength(2.0F, 3.0F)
			.sound(SoundType.WOOD)
			.noOcclusion()
	);
	public static final Block OAK_PIGEONHOLE = registerPigeonhole("oak_pigeonhole", MapColor.WOOD);
	public static final Block SPRUCE_PIGEONHOLE = registerPigeonhole("spruce_pigeonhole", MapColor.PODZOL);
	public static final Block BIRCH_PIGEONHOLE = registerPigeonhole("birch_pigeonhole", MapColor.SAND);
	public static final Block JUNGLE_PIGEONHOLE = registerPigeonhole("jungle_pigeonhole", MapColor.DIRT);
	public static final Block ACACIA_PIGEONHOLE = registerPigeonhole("acacia_pigeonhole", MapColor.COLOR_ORANGE);
	public static final Block DARK_OAK_PIGEONHOLE = registerPigeonhole("dark_oak_pigeonhole", MapColor.COLOR_BROWN);
	public static final Block MANGROVE_PIGEONHOLE = registerPigeonhole("mangrove_pigeonhole", MapColor.COLOR_RED);
	public static final Block CHERRY_PIGEONHOLE = registerPigeonhole("cherry_pigeonhole", MapColor.TERRACOTTA_WHITE);
	public static final Block BAMBOO_PIGEONHOLE = registerPigeonhole("bamboo_pigeonhole", MapColor.COLOR_YELLOW);
	public static final Block CRIMSON_PIGEONHOLE = registerPigeonhole("crimson_pigeonhole", MapColor.CRIMSON_STEM);
	public static final Block WARPED_PIGEONHOLE = registerPigeonhole("warped_pigeonhole", MapColor.WARPED_STEM);

	public static final Block PAPER_BOX = register(
		"paper_box",
		PaperBoxBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.strength(0.35F)
			.sound(SoundType.WOOL)
			.noOcclusion()
	);
	public static final Block PACKAGE = register(
		"package",
		PackageBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.strength(0.5F)
			.sound(SoundType.WOOL)
			.noOcclusion()
	);
	public static final Block SEALED_PACKAGE = register(
		"sealed_package",
		PackageBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.strength(0.6F)
			.sound(SoundType.WOOL)
			.noOcclusion()
	);
	public static final Block LETTER = register(
		"letter",
		LetterBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.strength(0.1F)
			.sound(SoundType.WOOL)
			.noCollision()
			.noOcclusion()
	);
	public static final Block SERVICE_LETTER = register(
		"service_letter",
		LetterBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.strength(0.1F)
			.sound(SoundType.WOOL)
			.noCollision()
			.noOcclusion()
	);
	public static final Block TATTERED_LETTER = register(
		"tattered_letter",
		LetterBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.strength(0.1F)
			.sound(SoundType.WOOL)
			.noCollision()
			.noOcclusion()
	);
	public static final Block PLUSHIE = register(
		"plushie",
		com.felgyle.ir.world.level.block.PlushieBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOL)
			.strength(0.4F)
			.sound(SoundType.WOOL)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED)
	);

	private static Block registerPigeonhole(final String name, final MapColor color) {
		return register(
			name,
			PigeonholeBlock::new,
			BlockBehaviour.Properties.of()
				.mapColor(color)
				.instrument(NoteBlockInstrument.BASS)
				.strength(1.8F, 2.5F)
				.sound(SoundType.WOOD)
		);
	}

	private static Block registerDustBlock(final String name, final MapColor mapColor) {
		return register(
			name,
			Block::new,
			BlockBehaviour.Properties.of()
				.mapColor(mapColor)
				.instrument(NoteBlockInstrument.SNARE)
				.strength(0.5F)
				.sound(SoundType.SAND)
		);
	}

	private static Block register(
		final String name,
		final Function<BlockBehaviour.Properties, Block> factory,
		final BlockBehaviour.Properties properties
	) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, IndustrialReNew.id(name));
		Block block = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static void initialize() {
		registerFlammables();
		registerStripping();
	}

	private static void registerFlammables() {
		FlammableBlockRegistry registry = FlammableBlockRegistry.getDefaultInstance();
		registry.add(RUBBER_LOG, 5, 5);
		registry.add(RUBBER_LOG_SAP, 5, 5);
		registry.add(STRIPPED_RUBBER_LOG, 5, 5);
		registry.add(RUBBER_WOOD, 5, 5);
		registry.add(STRIPPED_RUBBER_WOOD, 5, 5);
		registry.add(RUBBER_PLANKS, 5, 20);
		registry.add(RUBBER_STAIRS, 5, 20);
		registry.add(RUBBER_SLAB, 5, 20);
		registry.add(RUBBER_FENCE, 5, 20);
		registry.add(RUBBER_FENCE_GATE, 5, 20);
		registry.add(RUBBER_LEAVES, 30, 60);
		registry.add(RUBBER_LEAF_CARPET, 30, 60);
		registry.add(HOLLOW_OAK_LOG, 5, 5);
		registry.add(HOLLOW_BIRCH_LOG, 5, 5);
		registry.add(HOLLOW_SPRUCE_LOG, 5, 5);
		registry.add(HOLLOW_JUNGLE_LOG, 5, 5);
		registry.add(HOLLOW_ACACIA_LOG, 5, 5);
		registry.add(HOLLOW_DARK_OAK_LOG, 5, 5);
		registry.add(HOLLOW_MANGROVE_LOG, 5, 5);
		registry.add(HOLLOW_CHERRY_LOG, 5, 5);
		registry.add(HOLLOW_PALE_OAK_LOG, 5, 5);
		registry.add(HOLLOW_POPLAR_LOG, 5, 5);
		registry.add(HOLLOW_RUBBER_LOG, 5, 5);
	}

	private static void registerStripping() {
		BlockTransformerEvents.MODIFY.register((key, transforms, source, registries) -> {
			if (key.equals(BlockTransformers.AXE)) {
				transforms.add(
					BlockTransformer.BlockTransformData.builder(
							RuleBasedStateProvider.builder()
								.ifTrueThenProvide(BlockPredicate.matchesBlocks(RUBBER_LOG), new CopyPropertiesProvider(STRIPPED_RUBBER_LOG))
								.ifTrueThenProvide(BlockPredicate.matchesBlocks(RUBBER_WOOD), new CopyPropertiesProvider(STRIPPED_RUBBER_WOOD))
								.ifTrueThenProvide(BlockPredicate.matchesBlocks(RUBBER_LOG_SAP), STRIPPED_RUBBER_LOG)
								.build()
						)
						.sound(SoundEvents.AXE_STRIP)
						.build()
				);
			}
		});
	}
}
