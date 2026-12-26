package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.Ic2ArmorConfiguratorBlock;
import com.felgyle.ir.ic2.block.CableType;
import com.felgyle.ir.ic2.block.GeneratorType;
import com.felgyle.ir.ic2.block.Ic2CableBlock;
import com.felgyle.ir.ic2.block.Ic2ConstructionFoamBlock;
import com.felgyle.ir.ic2.block.Ic2CropMatronBlock;
import com.felgyle.ir.ic2.block.Ic2ElectrolyzerBlock;
import com.felgyle.ir.ic2.block.Ic2ExplosiveBlock;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlock;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlock;
import com.felgyle.ir.ic2.block.Ic2LuminatorBlock;
import com.felgyle.ir.ic2.block.Ic2MachineBlock;
import com.felgyle.ir.ic2.block.Ic2MagnetizerBlock;
import com.felgyle.ir.ic2.block.Ic2MassFabricatorBlock;
import com.felgyle.ir.ic2.block.Ic2MinerBlock;
import com.felgyle.ir.ic2.block.Ic2PersonalSafeBlock;
import com.felgyle.ir.ic2.block.Ic2PumpBlock;
import com.felgyle.ir.ic2.block.Ic2RubberSheetBlock;
import com.felgyle.ir.ic2.block.Ic2StorageBlock;
import com.felgyle.ir.ic2.block.Ic2TeleporterBlock;
import com.felgyle.ir.ic2.block.Ic2TerraformerBlock;
import com.felgyle.ir.ic2.block.Ic2TeslaCoilBlock;
import com.felgyle.ir.ic2.block.Ic2TradeOMatBlock;
import com.felgyle.ir.ic2.block.Ic2TransformerBlock;
import com.felgyle.ir.ic2.block.StorageType;
import com.felgyle.ir.ic2.block.TransformerType;
import com.felgyle.ir.ic2.crop.Ic2BarrelBlock;
import com.felgyle.ir.ic2.crop.Ic2CropBlock;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy2.Ic2BatteryStationBlock;
import com.felgyle.ir.ic2.energy2.Ic2CartEnergyStationBlock;
import com.felgyle.ir.ic2.energy2.Ic2ChargePadBlock;
import com.felgyle.ir.ic2.energy2.Ic2ChargingBenchBlock;
import com.felgyle.ir.ic2.energy2.Ic2EnergyOMatBlock;
import com.felgyle.ir.ic2.energy2.Ic2FluidOMatBlock;
import com.felgyle.ir.ic2.energy2.Ic2FluxGeneratorBlock;
import com.felgyle.ir.ic2.energy2.Ic2FusionReactorBlock;
import com.felgyle.ir.ic2.energy2.Ic2MultiblockTankBlock;
import com.felgyle.ir.ic2.energy2.Ic2PersonalTankBlock;
import com.felgyle.ir.ic2.energy2.Ic2PlasmafierBlock;
import com.felgyle.ir.ic2.energy2.Ic2ReactorPlannerBlock;
import com.felgyle.ir.ic2.energy2.Ic2RedirectorBlock;
import com.felgyle.ir.ic2.energy2.Ic2SteamReactorBlock;
import com.felgyle.ir.ic2.energy2.Ic2SteamTurbineBlock;
import com.felgyle.ir.ic2.energy2.Ic2TeleporterHubBlock;
import com.felgyle.ir.ic2.machine.Ic2AutoCrafterBlock;
import com.felgyle.ir.ic2.machine.Ic2ChunkloaderBlock;
import com.felgyle.ir.ic2.machine.Ic2CropHarvesterBlock;
import com.felgyle.ir.ic2.machine.Ic2CropLibraryBlock;
import com.felgyle.ir.ic2.machine.Ic2ElectricEnchanterBlock;
import com.felgyle.ir.ic2.machine.Ic2ElectricFisherBlock;
import com.felgyle.ir.ic2.machine.Ic2RocketMinerBlock;
import com.felgyle.ir.ic2.machine.Ic2UraniumEnricherBlock;
import com.felgyle.ir.ic2.machine.Ic2VillagerOMatBlock;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlock;
import com.felgyle.ir.ic2.reactor.Ic2ReactorChamberBlock;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.transport.Ic2FluidPipeBlock;
import com.felgyle.ir.ic2.transport.Ic2TransportTubeBlock;
import com.felgyle.ir.ic2.transport.PipeType;
import com.felgyle.ir.ic2.transport.TubeType;
import com.felgyle.ir.ic2.util.Ic2IndustrialWorktableBlock;
import com.felgyle.ir.ic2.util.Ic2MonitorBlock;
import com.felgyle.ir.ic2.util.Ic2PixelFoamBlock;
import com.felgyle.ir.ic2.util.Ic2PlayerDetectorBlock;
import com.felgyle.ir.ic2.util.Ic2SpecialtyExtraBlocks;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;

/**
 * Registers ALL IC2 Classic blocks across Stages 1–8.
 */
public final class Ic2Blocks {
	// ================= CABLES (14) =================
	public static final Block TIN_CABLE = registerCable(CableType.TIN);
	public static final Block COPPER_CABLE = registerCable(CableType.COPPER_UNINSULATED);
	public static final Block INSULATED_COPPER_CABLE = registerCable(CableType.COPPER_INSULATED);
	public static final Block GOLD_CABLE = registerCable(CableType.GOLD_UNINSULATED);
	public static final Block INSULATED_GOLD_CABLE = registerCable(CableType.GOLD_INSULATED_1X);
	public static final Block DOUBLE_INSULATED_GOLD_CABLE = registerCable(CableType.GOLD_INSULATED_2X);
	public static final Block HV_CABLE = registerCable(CableType.HV_UNINSULATED);
	public static final Block INSULATED_HV_CABLE = registerCable(CableType.HV_INSULATED_1X);
	public static final Block TRIPLE_INSULATED_HV_CABLE = registerCable(CableType.HV_INSULATED_3X);
	public static final Block GLASS_FIBRE_CABLE = registerCable(CableType.GLASS_FIBRE);
	public static final Block DETECTOR_CABLE = registerCable(CableType.DETECTOR);
	public static final Block SPLITTER_CABLE = registerCable(CableType.SPLITTER);
	public static final Block SUPER_CONDUCTOR_CABLE = registerCable(CableType.SUPER_CONDUCTOR);
	public static final Block PLASMA_CABLE = registerCable(CableType.PLASMA_CABLE);
	// Stage 11 Extra Cables (10)
	public static final Block BRONZE_CABLE = registerCable(CableType.BRONZE_UNINSULATED);
	public static final Block INSULATED_BRONZE_CABLE = registerCable(CableType.BRONZE_INSULATED_1X);
	public static final Block DOUBLE_INSULATED_BRONZE_CABLE = registerCable(CableType.BRONZE_INSULATED_2X);
	public static final Block IRON_CABLE = registerCable(CableType.IRON_UNINSULATED);
	public static final Block INSULATED_IRON_CABLE = registerCable(CableType.IRON_INSULATED_1X);
	public static final Block DOUBLE_INSULATED_IRON_CABLE = registerCable(CableType.IRON_INSULATED_2X);
	public static final Block QUAD_INSULATED_IRON_CABLE = registerCable(CableType.IRON_INSULATED_4X);
	public static final Block ALUMINIUM_CABLE = registerCable(CableType.ALUMINIUM_UNINSULATED);
	public static final Block INSULATED_ALUMINIUM_CABLE = registerCable(CableType.ALUMINIUM_INSULATED_1X);
	public static final Block COMPARING_CABLE = registerCable(CableType.COMPARING);

	// ================= CASINGS (5) =================
	public static final Block MACHINE_BLOCK = register("machine_block", Block::new, machineProps());
	public static final Block MACHINE_BLOCK_PLATED = register("machine_block_plated", Block::new, machineProps());
	public static final Block ADVANCED_MACHINE_BLOCK = register("advanced_machine_block", Block::new, advancedMachineProps());
	public static final Block STABILIZED_MACHINE_BLOCK = register("stabilized_machine_block", Block::new, advancedMachineProps());
	public static final Block COLOSSAL_BASE = register("colossal_base", Block::new, advancedMachineProps());

	// ================= GENERATORS (17) =================
	public static final Block GENERATOR = registerGenerator(GeneratorType.GENERATOR);
	public static final Block GEOTHERMAL_GENERATOR = registerGenerator(GeneratorType.GEOTHERMAL);
	public static final Block SOLAR_PANEL = registerGenerator(GeneratorType.SOLAR);
	public static final Block LV_SOLAR_PANEL = registerGenerator(GeneratorType.LV_SOLAR);
	public static final Block MV_SOLAR_PANEL = registerGenerator(GeneratorType.MV_SOLAR);
	public static final Block HV_SOLAR_PANEL = registerGenerator(GeneratorType.HV_SOLAR);
	public static final Block WATER_MILL = registerGenerator(GeneratorType.WATER_MILL);
	public static final Block WIND_MILL = registerGenerator(GeneratorType.WIND_MILL);
	// Stage 6 Expanded Generators
	public static final Block LV_WATER_MILL = registerGenerator(GeneratorType.LV_WATER_MILL);
	public static final Block MV_WATER_MILL = registerGenerator(GeneratorType.MV_WATER_MILL);
	public static final Block HV_WATER_MILL = registerGenerator(GeneratorType.HV_WATER_MILL);
	public static final Block OCEAN_GENERATOR = registerGenerator(GeneratorType.OCEAN_GENERATOR);
	public static final Block WAVE_GENERATOR = registerGenerator(GeneratorType.WAVE_GENERATOR);
	public static final Block THERMAL_GENERATOR = registerGenerator(GeneratorType.THERMAL_GENERATOR);
	public static final Block SLAG_GENERATOR = registerGenerator(GeneratorType.SLAG_GENERATOR);
	public static final Block LIQUID_FUEL_GENERATOR = registerGenerator(GeneratorType.LIQUID_FUEL_GENERATOR);
	public static final Block WIND_TURBINE = registerGenerator(GeneratorType.WIND_TURBINE);
	// Stage 11 Compressed Solar Panels, Solar Turbine & Multiblock Power
	public static final Block SOLAR_PANEL_COMPRESSED = registerGenerator(GeneratorType.SOLAR_COMPRESSED);
	public static final Block LV_SOLAR_PANEL_COMPRESSED = registerGenerator(GeneratorType.LV_SOLAR_COMPRESSED);
	public static final Block MV_SOLAR_PANEL_COMPRESSED = registerGenerator(GeneratorType.MV_SOLAR_COMPRESSED);
	public static final Block HV_SOLAR_PANEL_COMPRESSED = registerGenerator(GeneratorType.HV_SOLAR_COMPRESSED);
	public static final Block SOLAR_TURBINE = registerGenerator(GeneratorType.SOLAR_TURBINE);
	public static final Block FUEL_BOILER = registerGenerator(GeneratorType.FUEL_BOILER);
	public static final Block STEAM_TUNNEL = registerGenerator(GeneratorType.STEAM_TUNNEL);

	// ================= ENERGY STORAGES (9) =================
	public static final Block BATBOX = registerStorage(StorageType.BATBOX);
	public static final Block MFE = registerStorage(StorageType.MFE);
	public static final Block MFSU = registerStorage(StorageType.MFSU);
	public static final Block PESU = registerStorage(StorageType.PESU);
	public static final Block ESU = registerStorage(StorageType.ESU);
	public static final Block ISU = registerStorage(StorageType.ISU);
	public static final Block PERSONAL_BATBOX = registerStorage(StorageType.PERSONAL_BATBOX);
	public static final Block PERSONAL_MFE = registerStorage(StorageType.PERSONAL_MFE);
	public static final Block PERSONAL_MFSU = registerStorage(StorageType.PERSONAL_MFSU);

	// ================= TRANSFORMERS (6) =================
	public static final Block LV_TRANSFORMER = registerTransformer(TransformerType.LV);
	public static final Block MV_TRANSFORMER = registerTransformer(TransformerType.MV);
	public static final Block HV_TRANSFORMER = registerTransformer(TransformerType.HV);
	public static final Block EV_TRANSFORMER = registerTransformer(TransformerType.EV);
	public static final Block IV_TRANSFORMER = registerTransformer(TransformerType.IV);
	public static final Block ADJUSTABLE_TRANSFORMER = registerTransformer(TransformerType.ADJUSTABLE);

	// ================= PROCESSING MACHINES (26 = Iron Furnace + 25 Electric Machines) =================
	public static final Block IRON_FURNACE = register("iron_furnace", Ic2IronFurnaceBlock::new, machineProps());
	public static final Block ELECTRIC_FURNACE = registerMachine(Ic2MachineType.ELECTRIC_FURNACE);
	public static final Block MACERATOR = registerMachine(Ic2MachineType.MACERATOR);
	public static final Block EXTRACTOR = registerMachine(Ic2MachineType.EXTRACTOR);
	public static final Block COMPRESSOR = registerMachine(Ic2MachineType.COMPRESSOR);
	public static final Block RECYCLER = registerMachine(Ic2MachineType.RECYCLER);
	public static final Block INDUCTION_FURNACE = registerMachine(Ic2MachineType.INDUCTION_FURNACE);
	// Stage 5 Advanced MV/HV/EV & Colossal Processing Machines
	public static final Block ROTARY_MACERATOR = registerMachine(Ic2MachineType.ROTARY_MACERATOR);
	public static final Block SINGULARITY_COMPRESSOR = registerMachine(Ic2MachineType.SINGULARITY_COMPRESSOR);
	public static final Block CENTRIFUGAL_EXTRACTOR = registerMachine(Ic2MachineType.CENTRIFUGAL_EXTRACTOR);
	public static final Block COMPACTING_RECYCLER = registerMachine(Ic2MachineType.COMPACTING_RECYCLER);
	public static final Block SAWMILL = registerMachine(Ic2MachineType.SAWMILL);
	public static final Block ALLOY_SMELTER = registerMachine(Ic2MachineType.ALLOY_SMELTER);
	public static final Block CANNER = registerMachine(Ic2MachineType.CANNER);
	public static final Block VACUUM_CANNER = registerMachine(Ic2MachineType.VACUUM_CANNER);
	public static final Block ELECTRIC_BLAST_FURNACE = registerMachine(Ic2MachineType.ELECTRIC_BLAST_FURNACE);
	public static final Block ELECTRIC_SMOKER = registerMachine(Ic2MachineType.ELECTRIC_SMOKER);
	public static final Block RARE_EARTH_EXTRACTOR = registerMachine(Ic2MachineType.RARE_EARTH_EXTRACTOR);
	public static final Block ORE_WASHER = registerMachine(Ic2MachineType.ORE_WASHER);
	public static final Block REFINERY = registerMachine(Ic2MachineType.REFINERY);
	public static final Block WOOD_GASIFICATOR = registerMachine(Ic2MachineType.WOOD_GASIFICATOR);
	public static final Block COLOSSAL_FURNACE = registerMachine(Ic2MachineType.COLOSSAL_FURNACE);
	public static final Block COLOSSAL_MACERATOR = registerMachine(Ic2MachineType.COLOSSAL_MACERATOR);
	public static final Block COLOSSAL_COMPRESSOR = registerMachine(Ic2MachineType.COLOSSAL_COMPRESSOR);
	public static final Block COLOSSAL_EXTRACTOR = registerMachine(Ic2MachineType.COLOSSAL_EXTRACTOR);
	public static final Block COLOSSAL_RECYCLER = registerMachine(Ic2MachineType.COLOSSAL_RECYCLER);
	// Stage 10-11 Stone, Induction & Pressure Machines
	public static final Block STONE_MACERATOR = registerMachine(Ic2MachineType.STONE_MACERATOR);
	public static final Block STONE_CANNER = registerMachine(Ic2MachineType.STONE_CANNER);
	public static final Block STONE_WOOD_GASIFICATOR = registerMachine(Ic2MachineType.STONE_WOOD_GASIFICATOR);
	public static final Block INDUCTION_BLAST_FURNACE = registerMachine(Ic2MachineType.INDUCTION_BLAST_FURNACE);
	public static final Block INDUCTION_SMOKER = registerMachine(Ic2MachineType.INDUCTION_SMOKER);
	public static final Block CENTRIFUGAL_RARE_EARTH_EXTRACTOR = registerMachine(Ic2MachineType.CENTRIFUGAL_RARE_EARTH_EXTRACTOR);
	public static final Block SLOW_GRINDER = registerMachine(Ic2MachineType.SLOW_GRINDER);
	public static final Block PRESSURE_ALLOY_FURNACE = registerMachine(Ic2MachineType.PRESSURE_ALLOY_FURNACE);

	// ================= STAGE 3: URANIUM, REINFORCED, FOAM, EXPLOSIVES, REACTOR & ADVANCED MACHINES =================
	public static final Block URANIUM_ORE = register("uranium_ore", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.STONE));
	public static final Block DEEPSLATE_URANIUM_ORE = register("deepslate_uranium_ore", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(5.5F, 6.0F).sound(SoundType.DEEPSLATE));
	public static final Block URANIUM_BLOCK = register("uranium_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).requiresCorrectToolForDrops().strength(5.0F, 8.0F).sound(SoundType.METAL));

	public static final Block REINFORCED_STONE = register("reinforced_stone", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(40.0F, 150.0F).sound(SoundType.STONE));
	public static final Block REINFORCED_GLASS = register("reinforced_glass", TransparentBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.NONE).requiresCorrectToolForDrops().strength(25.0F, 150.0F).sound(SoundType.GLASS).noOcclusion());
	public static final Block REINFORCED_DOOR = register("reinforced_door", props -> new DoorBlock(BlockSetType.IRON, props),
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(30.0F, 150.0F).sound(SoundType.METAL).noOcclusion());

	public static final Block CONSTRUCTION_FOAM = register("construction_foam", Ic2ConstructionFoamBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2F, 0.2F).noCollision().noOcclusion().randomTicks().sound(SoundType.SLIME_BLOCK));
	public static final Block CF_WALL = register("cf_wall", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).requiresCorrectToolForDrops().strength(3.0F, 12.0F).sound(SoundType.STONE));

	public static final Block INDUSTRIAL_TNT = register("industrial_tnt", props -> new Ic2ExplosiveBlock(props, false),
		BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).instabreak().sound(SoundType.GRASS));
	public static final Block NUKE = register("nuke", props -> new Ic2ExplosiveBlock(props, true),
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 2.0F).sound(SoundType.METAL));

	public static final Block NUCLEAR_REACTOR = register("nuclear_reactor", Ic2ReactorBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2ReactorBlock.ACTIVE) ? 12 : 0));
	public static final Block REACTOR_CHAMBER = register("reactor_chamber", Ic2ReactorChamberBlock::new, advancedMachineProps());

	public static final Block MASS_FABRICATOR = register("mass_fabricator", Ic2MassFabricatorBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2MassFabricatorBlock.ACTIVE) ? 12 : 0));
	public static final Block MINER = register("miner", Ic2MinerBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2MinerBlock.ACTIVE) ? 8 : 0));
	public static final Block MINING_PIPE = register("mining_pipe", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 4.0F).sound(SoundType.METAL).noOcclusion());
	public static final Block PUMP = register("pump", Ic2PumpBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2PumpBlock.ACTIVE) ? 8 : 0));
	public static final Block TELEPORTER = register("teleporter", Ic2TeleporterBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2TeleporterBlock.ACTIVE) ? 13 : 0));

	// ================= STAGE 4: CROPS, BREWING, PERSONAL, TRANSPORT, DEFENSE & SPECIALTY =================
	public static final Block CROP_STICKS = register("crop_sticks", Ic2CropBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).noCollision().noOcclusion().randomTicks().sound(SoundType.WOOD));
	public static final Block BOOZE_BARREL = register("booze_barrel", Ic2BarrelBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 4.0F).sound(SoundType.WOOD));
	public static final Block PERSONAL_SAFE = register("personal_safe", Ic2PersonalSafeBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(5.0F, 6000.0F).sound(SoundType.METAL));
	public static final Block TRADE_O_MAT = register("trade_o_mat", Ic2TradeOMatBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 6000.0F).sound(SoundType.METAL));

	public static final Block SCAFFOLD = register("scaffold", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5F, 1.0F).noOcclusion().sound(SoundType.WOOD));
	public static final Block IRON_SCAFFOLD = register("iron_scaffold", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.METAL));
	public static final Block IRON_FENCE = register("iron_fence", IronBarsBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.0F, 8.0F).noOcclusion().sound(SoundType.METAL));
	public static final Block RUBBER_SHEET = register("rubber_sheet", Ic2RubberSheetBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.4F, 1.0F).noOcclusion().sound(SoundType.WOOL));

	public static final Block MAGNETIZER = register("magnetizer", Ic2MagnetizerBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2MagnetizerBlock.ACTIVE) ? 7 : 0));
	public static final Block LUMINATOR = register("luminator", Ic2LuminatorBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.8F, 2.0F).noOcclusion().sound(SoundType.GLASS)
			.lightLevel(st -> st.getValue(Ic2LuminatorBlock.ACTIVE) ? 15 : 0));
	public static final Block TESLA_COIL = register("tesla_coil", Ic2TeslaCoilBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2TeslaCoilBlock.ACTIVE) ? 10 : 0));
	public static final Block ELECTROLYZER = register("electrolyzer", Ic2ElectrolyzerBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2ElectrolyzerBlock.ACTIVE) ? 9 : 0));
	public static final Block TERRAFORMER = register("terraformer", Ic2TerraformerBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2TerraformerBlock.ACTIVE) ? 11 : 0));
	public static final Block CROP_MATRON = register("crop_matron", Ic2CropMatronBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2CropMatronBlock.ACTIVE) ? 7 : 0));

	// ================= STAGE 5: SPECIALIZED AUTOMATION MACHINES (9) =================
	public static final Block AUTO_CRAFTER = register("auto_crafter", Ic2AutoCrafterBlock::new, advancedMachineProps());
	public static final Block ELECTRIC_ENCHANTER = register("electric_enchanter", Ic2ElectricEnchanterBlock::new,
		advancedMachineProps().noOcclusion().lightLevel(st -> st.getValue(Ic2ElectricEnchanterBlock.ACTIVE) ? 10 : 0));
	public static final Block ELECTRIC_FISHER = register("electric_fisher", Ic2ElectricFisherBlock::new, advancedMachineProps());
	public static final Block VILLAGER_O_MAT = register("villager_o_mat", Ic2VillagerOMatBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2VillagerOMatBlock.ACTIVE) ? 8 : 0));
	public static final Block URANIUM_ENRICHER = register("uranium_enricher", Ic2UraniumEnricherBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2UraniumEnricherBlock.ACTIVE) ? 11 : 0));
	public static final Block CHUNKLOADER = register("chunkloader", Ic2ChunkloaderBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2ChunkloaderBlock.ACTIVE) ? 10 : 0));
	public static final Block ROCKET_MINER = register("rocket_miner", Ic2RocketMinerBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2RocketMinerBlock.ACTIVE) ? 11 : 0));
	public static final Block CROP_HARVESTER = register("crop_harvester", Ic2CropHarvesterBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2CropHarvesterBlock.ACTIVE) ? 8 : 0));
	public static final Block CROP_LIBRARY = register("crop_library", Ic2CropLibraryBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2CropLibraryBlock.ACTIVE) ? 9 : 0));

	// ================= STAGE 6: STEAM, FUSION, CHARGE PADS, BENCHES, STATIONS & PERSONAL (20) =================
	public static final Block STEAM_REACTOR = register("steam_reactor", Ic2SteamReactorBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2SteamReactorBlock.ACTIVE) ? 10 : 0));
	public static final Block STEAM_TURBINE = register("steam_turbine", Ic2SteamTurbineBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2SteamTurbineBlock.ACTIVE) ? 9 : 0));
	public static final Block PLASMAFIER = register("plasmafier", Ic2PlasmafierBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2PlasmafierBlock.ACTIVE) ? 13 : 0));
	public static final Block FUSION_REACTOR = register("fusion_reactor", Ic2FusionReactorBlock::new,
		advancedMachineProps().lightLevel(st -> 12));

	public static final Block CHARGE_PAD_STATIC = registerChargePad(Ic2ChargePadBlock.PadTier.STATIC);
	public static final Block CHARGE_PAD_CRYSTALIZOR = registerChargePad(Ic2ChargePadBlock.PadTier.CRYSTALIZOR);
	public static final Block CHARGE_PAD_LAPOTRONIC = registerChargePad(Ic2ChargePadBlock.PadTier.LAPOTRONIC);
	public static final Block CHARGE_PAD_FISSION = registerChargePad(Ic2ChargePadBlock.PadTier.FISSION);

	public static final Block CHARGING_BENCH_LV = register("charging_bench_lv", p -> new Ic2ChargingBenchBlock(EuTier.LV, 40_000, p), machineProps());
	public static final Block CHARGING_BENCH_MV = register("charging_bench_mv", p -> new Ic2ChargingBenchBlock(EuTier.MV, 600_000, p), machineProps());
	public static final Block CHARGING_BENCH_HV = register("charging_bench_hv", p -> new Ic2ChargingBenchBlock(EuTier.HV, 10_000_000, p), advancedMachineProps());
	public static final Block CHARGING_BENCH_EV = register("charging_bench_ev", p -> new Ic2ChargingBenchBlock(EuTier.EV, 40_000_000, p), advancedMachineProps());

	public static final Block BATTERY_STATION_LV = register("battery_station_lv", p -> new Ic2BatteryStationBlock(EuTier.LV, 40_000, p), machineProps());
	public static final Block BATTERY_STATION_MV = register("battery_station_mv", p -> new Ic2BatteryStationBlock(EuTier.MV, 600_000, p), machineProps());
	public static final Block BATTERY_STATION_HV = register("battery_station_hv", p -> new Ic2BatteryStationBlock(EuTier.HV, 10_000_000, p), advancedMachineProps());
	public static final Block BATTERY_STATION_EV = register("battery_station_ev", p -> new Ic2BatteryStationBlock(EuTier.EV, 40_000_000, p), advancedMachineProps());

	public static final Block ENERGY_O_MAT = register("energy_o_mat", Ic2EnergyOMatBlock::new, machineProps());
	public static final Block FLUID_O_MAT = register("fluid_o_mat", Ic2FluidOMatBlock::new, machineProps());
	public static final Block PERSONAL_TANK = register("personal_tank", Ic2PersonalTankBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(5.0F, 6000.0F).sound(SoundType.METAL));
	public static final Block REACTOR_PLANNER = register("reactor_planner", Ic2ReactorPlannerBlock::new, machineProps());
	public static final Block TELEPORTER_HUB = register("teleporter_hub", Ic2TeleporterHubBlock::new,
		advancedMachineProps().lightLevel(st -> st.getValue(Ic2TeleporterHubBlock.ACTIVE) ? 14 : 0));

	// ================= STAGE 7: TRANSPORT TUBES (16) & FLUID PIPES (8) =================
	public static final Block TRANSPORT_TUBE = registerTube(TubeType.BASE);
	public static final Block EXTRACTION_TUBE = registerTube(TubeType.EXTRACTION);
	public static final Block FILTERED_EXTRACTION_TUBE = registerTube(TubeType.FILTERED_EXTRACTION);
	public static final Block INSERTION_TUBE = registerTube(TubeType.INSERTION);
	public static final Block FILTER_TUBE = registerTube(TubeType.FILTER);
	public static final Block ROUND_ROBIN_TUBE = registerTube(TubeType.ROUND_ROBIN);
	public static final Block REQUEST_TUBE = registerTube(TubeType.REQUEST);
	public static final Block PROVIDER_TUBE = registerTube(TubeType.PROVIDER);
	public static final Block STACKING_TUBE = registerTube(TubeType.STACKING);
	public static final Block TELEPORT_TUBE = registerTube(TubeType.TELEPORT);
	public static final Block VOID_TUBE = registerTube(TubeType.VOID);
	public static final Block PICKUP_TUBE = registerTube(TubeType.PICKUP);
	public static final Block DIRECTIONAL_TUBE = registerTube(TubeType.DIRECTIONAL);
	public static final Block LIMITER_TUBE = registerTube(TubeType.LIMITER);
	public static final Block REDSTONE_TUBE = registerTube(TubeType.REDSTONE);
	public static final Block SPEED_TUBE = registerTube(TubeType.SPEED);
	public static final Block HOVER_TUBE = registerTube(TubeType.HOVER);
	public static final Block SWITCH_TUBE = registerTube(TubeType.SWITCH);
	public static final Block DROPPING_TUBE = registerTube(TubeType.DROPPING);
	public static final Block DYEING_TUBE = registerTube(TubeType.DYEING);
	public static final Block COLOR_FILTER_TUBE = registerTube(TubeType.COLOR_FILTER);
	public static final Block FLUID_TUBE = registerTube(TubeType.FLUID);
	public static final Block STICKY_TUBE = registerTube(TubeType.STICKY);

	public static final Block SMALL_PIPE = registerPipe(PipeType.SMALL);
	public static final Block CAPACITY_PIPE = registerPipe(PipeType.CAPACITY);
	public static final Block PRESSURE_PIPE = registerPipe(PipeType.PRESSURE);
	public static final Block DETECTOR_PIPE = registerPipe(PipeType.DETECTOR);
	public static final Block SPLITTER_PIPE = registerPipe(PipeType.SPLITTER);
	public static final Block VOID_PIPE = registerPipe(PipeType.VOID);
	public static final Block SIMPLE_FLUID_PUMP = registerPipe(PipeType.SIMPLE_PUMP);
	public static final Block ELECTRIC_FLUID_PUMP = registerPipe(PipeType.ELECTRIC_PUMP);

	// ================= STAGE 8: ARMOR CONFIGURATOR, WORKTABLE, PLAYER DETECTOR, 16 COLORED CFOAM & PIXEL FOAM =================
	public static final Block ARMOR_CONFIGURATOR = register("armor_configurator", Ic2ArmorConfiguratorBlock::new, machineProps());
	public static final Block INDUSTRIAL_WORKTABLE = register("industrial_worktable", Ic2IndustrialWorktableBlock::new, machineProps());
	public static final Block PLAYER_DETECTOR = register("player_detector", Ic2PlayerDetectorBlock::new,
		machineProps().noOcclusion().lightLevel(st -> st.getValue(Ic2PlayerDetectorBlock.ACTIVE) ? 7 : 0));
	public static final Block PIXEL_FOAM = register("pixel_foam", Ic2PixelFoamBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).requiresCorrectToolForDrops().strength(3.0F, 12.0F).sound(SoundType.STONE));

	// ================= STAGES 9-12: COMPLETE IC2 CLASSIC PARITY BLOCKS =================
	public static final Block NETHER_ALUMINIUM_ORE = register("nether_aluminium_ore", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).requiresCorrectToolForDrops().strength(3.0F, 4.0F).sound(SoundType.NETHER_ORE));
	public static final Block ALUMINIUM_BLOCK = register("aluminium_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.METAL));
	public static final Block RAW_ALUMINIUM_BLOCK = register("raw_aluminium_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.STONE));
	public static final Block REFINED_IRON_BLOCK = register("refined_iron_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(5.0F, 10.0F).sound(SoundType.METAL));
	public static final Block CHARCOAL_BLOCK = register("charcoal_block", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.STONE));
	public static final Block IRIDIUM_STONE = register("iridium_stone", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(50.0F, 600.0F).sound(SoundType.STONE));
	public static final Block REINFORCED_BRICK = register("reinforced_brick", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(40.0F, 150.0F).sound(SoundType.STONE));
	public static final Block REINFORCED_CRACKED_STONE = register("reinforced_cracked_stone", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(35.0F, 120.0F).sound(SoundType.STONE));
	public static final Block REINFORCED_CLEAR_GLASS = register("reinforced_clear_glass", TransparentBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.NONE).requiresCorrectToolForDrops().strength(25.0F, 150.0F).sound(SoundType.GLASS).noOcclusion());
	public static final Block STEAM_REACTOR_CHAMBER = register("steam_reactor_chamber", Ic2ReactorChamberBlock::new, advancedMachineProps());

	// Cart Energy Loaders & Unloaders (8)
	public static final Block LOADER_LV = register("loader_lv", p -> new Ic2CartEnergyStationBlock(EuTier.LV, false, p), machineProps());
	public static final Block LOADER_MV = register("loader_mv", p -> new Ic2CartEnergyStationBlock(EuTier.MV, false, p), machineProps());
	public static final Block LOADER_HV = register("loader_hv", p -> new Ic2CartEnergyStationBlock(EuTier.HV, false, p), advancedMachineProps());
	public static final Block LOADER_EV = register("loader_ev", p -> new Ic2CartEnergyStationBlock(EuTier.EV, false, p), advancedMachineProps());
	public static final Block UNLOADER_LV = register("unloader_lv", p -> new Ic2CartEnergyStationBlock(EuTier.LV, true, p), machineProps());
	public static final Block UNLOADER_MV = register("unloader_mv", p -> new Ic2CartEnergyStationBlock(EuTier.MV, true, p), machineProps());
	public static final Block UNLOADER_HV = register("unloader_hv", p -> new Ic2CartEnergyStationBlock(EuTier.HV, true, p), advancedMachineProps());
	public static final Block UNLOADER_EV = register("unloader_ev", p -> new Ic2CartEnergyStationBlock(EuTier.EV, true, p), advancedMachineProps());

	// Flux Generators, Redirectors, Monitor, IV Charging/Battery, Creative Source
	public static final Block FLUX_GENERATOR_LV = register("flux_generator_lv", p -> new Ic2FluxGeneratorBlock(EuTier.LV, p), machineProps());
	public static final Block FLUX_GENERATOR_MV = register("flux_generator_mv", p -> new Ic2FluxGeneratorBlock(EuTier.MV, p), machineProps());
	public static final Block FLUX_GENERATOR_HV = register("flux_generator_hv", p -> new Ic2FluxGeneratorBlock(EuTier.HV, p), advancedMachineProps());
	public static final Block REDIRECTOR_MASTER = register("redirector_master", p -> new Ic2RedirectorBlock(true, p), advancedMachineProps());
	public static final Block REDIRECTOR_SLAVE = register("redirector_slave", p -> new Ic2RedirectorBlock(false, p), advancedMachineProps());
	public static final Block MONITOR = register("monitor", Ic2MonitorBlock::new,
		machineProps().lightLevel(st -> st.getValue(Ic2MonitorBlock.ACTIVE) ? 9 : 0));
	public static final Block CHARGING_BENCH_IV = register("charging_bench_iv", p -> new Ic2ChargingBenchBlock(EuTier.IV, 200_000_000, p), advancedMachineProps());
	public static final Block BATTERY_STATION_IV = register("battery_station_iv", p -> new Ic2BatteryStationBlock(EuTier.IV, 200_000_000, p), advancedMachineProps());
	public static final Block CREATIVE_SOURCE = register("creative_source", Ic2SpecialtyExtraBlocks.CreativeSourceBlock::new,
		advancedMachineProps().strength(-1.0F, 3600000.0F).lightLevel(st -> 12));

	// Multiblock Industrial Tank & Valves (4)
	public static final Block TANK_WALL = register("tank_wall", TransparentBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 10.0F).sound(SoundType.GLASS).noOcclusion());
	public static final Block TANK_VALVE = register("tank_valve", p -> new Ic2MultiblockTankBlock(Ic2MultiblockTankBlock.ValveKind.NORMAL, p), machineProps());
	public static final Block TANK_VALVE_PUSHING = register("tank_valve_pushing", p -> new Ic2MultiblockTankBlock(Ic2MultiblockTankBlock.ValveKind.PUSHING, p), machineProps());
	public static final Block TANK_VALVE_TELEPORTING = register("tank_valve_teleporting", p -> new Ic2MultiblockTankBlock(Ic2MultiblockTankBlock.ValveKind.TELEPORTING, p), advancedMachineProps());

	// Machine Expansion Blocks (5) + Utility / Specialty Blocks + 4 Placeable IC2 Cakes
	public static final Block STORAGE_EXPANSION = register("storage_expansion", Block::new, machineProps());
	public static final Block BUFFER_STORAGE_EXPANSION = register("buffer_storage_expansion", Block::new, machineProps());
	public static final Block FLUID_EXPANSION = register("fluid_expansion", Block::new, machineProps());
	public static final Block UU_EXPANSION = register("uu_expansion", Block::new, advancedMachineProps());
	public static final Block MEMORY_EXPANSION = register("memory_expansion", Block::new, machineProps());
	public static final Block SOUND_BEACON = register("sound_beacon", Ic2SpecialtyExtraBlocks.SoundBeaconBlock::new, machineProps());
	public static final Block ADVANCED_COMPARATOR = register("advanced_comparator", Ic2SpecialtyExtraBlocks.AdvancedComparatorBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F).noOcclusion().sound(SoundType.METAL));
	public static final Block RESIN_SHEET = register("resin_sheet", Ic2SpecialtyExtraBlocks.ResinSheetBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.3F).noOcclusion().sound(SoundType.SLIME_BLOCK));
	public static final Block TREETAP_AND_BUCKET = register("treetap_and_bucket", Ic2SpecialtyExtraBlocks.TreetapAndBucketBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).randomTicks().noOcclusion().sound(SoundType.WOOD));
	public static final Block PLANTER_POT = register("planter_pot", Ic2SpecialtyExtraBlocks.PlanterPotBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(1.2F).noOcclusion().sound(SoundType.STONE));
	public static final Block CONSTRUCTION_LIGHT = register("construction_light", Ic2LuminatorBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8F).noOcclusion().sound(SoundType.GLASS)
			.lightLevel(st -> st.getValue(Ic2LuminatorBlock.ACTIVE) ? 15 : 8));
	public static final Block ADJUSTABLE_LUMINATOR = register("adjustable_luminator", Ic2LuminatorBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.8F).noOcclusion().sound(SoundType.GLASS)
			.lightLevel(st -> st.getValue(Ic2LuminatorBlock.ACTIVE) ? 15 : 0));
	public static final Block CHOCOLATE_CAKE_BLOCK = register("chocolate_cake_block", p -> new Ic2SpecialtyExtraBlocks.Ic2CakeBlock(Ic2SpecialtyExtraBlocks.Ic2CakeBlock.Flavor.CHOCOLATE, p),
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.5F).sound(SoundType.WOOL).noOcclusion());
	public static final Block COFFEE_CAKE_BLOCK = register("coffee_cake_block", p -> new Ic2SpecialtyExtraBlocks.Ic2CakeBlock(Ic2SpecialtyExtraBlocks.Ic2CakeBlock.Flavor.COFFEE, p),
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.5F).sound(SoundType.WOOL).noOcclusion());
	public static final Block HONEY_CAKE_BLOCK = register("honey_cake_block", p -> new Ic2SpecialtyExtraBlocks.Ic2CakeBlock(Ic2SpecialtyExtraBlocks.Ic2CakeBlock.Flavor.HONEY, p),
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.WOOL).noOcclusion());
	public static final Block LEMON_CAKE_BLOCK = register("lemon_cake_block", p -> new Ic2SpecialtyExtraBlocks.Ic2CakeBlock(Ic2SpecialtyExtraBlocks.Ic2CakeBlock.Flavor.LEMON, p),
		BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.WOOL).noOcclusion());

	public static final Map<DyeColor, Block> COLORED_CF_WALLS = registerColoredCfWalls();

	public static Block coloredCfWall(final DyeColor color) {
		return COLORED_CF_WALLS.getOrDefault(color, CF_WALL);
	}

	public static boolean isCfWallBlock(final Block block) {
		return block == CF_WALL || COLORED_CF_WALLS.containsValue(block);
	}

	// ================= GROUP ARRAYS FOR BLOCK ENTITIES =================
	public static final Block[] ALL_CABLES = {
		TIN_CABLE, COPPER_CABLE, INSULATED_COPPER_CABLE,
		GOLD_CABLE, INSULATED_GOLD_CABLE, DOUBLE_INSULATED_GOLD_CABLE,
		HV_CABLE, INSULATED_HV_CABLE, TRIPLE_INSULATED_HV_CABLE,
		GLASS_FIBRE_CABLE, DETECTOR_CABLE, SPLITTER_CABLE,
		SUPER_CONDUCTOR_CABLE, PLASMA_CABLE,
		BRONZE_CABLE, INSULATED_BRONZE_CABLE, DOUBLE_INSULATED_BRONZE_CABLE,
		IRON_CABLE, INSULATED_IRON_CABLE, DOUBLE_INSULATED_IRON_CABLE, QUAD_INSULATED_IRON_CABLE,
		ALUMINIUM_CABLE, INSULATED_ALUMINIUM_CABLE, COMPARING_CABLE
	};

	public static final Block[] ALL_GENERATORS = {
		GENERATOR, GEOTHERMAL_GENERATOR,
		SOLAR_PANEL, LV_SOLAR_PANEL, MV_SOLAR_PANEL, HV_SOLAR_PANEL,
		WATER_MILL, WIND_MILL,
		LV_WATER_MILL, MV_WATER_MILL, HV_WATER_MILL,
		OCEAN_GENERATOR, WAVE_GENERATOR, THERMAL_GENERATOR,
		SLAG_GENERATOR, LIQUID_FUEL_GENERATOR, WIND_TURBINE,
		SOLAR_PANEL_COMPRESSED, LV_SOLAR_PANEL_COMPRESSED, MV_SOLAR_PANEL_COMPRESSED, HV_SOLAR_PANEL_COMPRESSED,
		SOLAR_TURBINE, FUEL_BOILER, STEAM_TUNNEL
	};

	public static final Block[] ALL_STORAGES = {
		BATBOX, MFE, MFSU, PESU, ESU, ISU,
		PERSONAL_BATBOX, PERSONAL_MFE, PERSONAL_MFSU
	};

	public static final Block[] ALL_TRANSFORMERS = {
		LV_TRANSFORMER, MV_TRANSFORMER, HV_TRANSFORMER,
		EV_TRANSFORMER, IV_TRANSFORMER, ADJUSTABLE_TRANSFORMER
	};

	public static final Block[] ALL_MACHINES = {
		ELECTRIC_FURNACE, MACERATOR, EXTRACTOR, COMPRESSOR, RECYCLER, INDUCTION_FURNACE,
		ROTARY_MACERATOR, SINGULARITY_COMPRESSOR, CENTRIFUGAL_EXTRACTOR, COMPACTING_RECYCLER,
		SAWMILL, ALLOY_SMELTER, CANNER, VACUUM_CANNER, ELECTRIC_BLAST_FURNACE, ELECTRIC_SMOKER,
		RARE_EARTH_EXTRACTOR, ORE_WASHER, REFINERY, WOOD_GASIFICATOR,
		COLOSSAL_FURNACE, COLOSSAL_MACERATOR, COLOSSAL_COMPRESSOR, COLOSSAL_EXTRACTOR, COLOSSAL_RECYCLER,
		STONE_MACERATOR, STONE_CANNER, STONE_WOOD_GASIFICATOR,
		INDUCTION_BLAST_FURNACE, INDUCTION_SMOKER, CENTRIFUGAL_RARE_EARTH_EXTRACTOR,
		SLOW_GRINDER, PRESSURE_ALLOY_FURNACE
	};

	public static final Block[] ALL_CHARGE_PADS = {
		CHARGE_PAD_STATIC, CHARGE_PAD_CRYSTALIZOR, CHARGE_PAD_LAPOTRONIC, CHARGE_PAD_FISSION
	};

	public static final Block[] ALL_CHARGING_BENCHES = {
		CHARGING_BENCH_LV, CHARGING_BENCH_MV, CHARGING_BENCH_HV, CHARGING_BENCH_EV, CHARGING_BENCH_IV
	};

	public static final Block[] ALL_BATTERY_STATIONS = {
		BATTERY_STATION_LV, BATTERY_STATION_MV, BATTERY_STATION_HV, BATTERY_STATION_EV, BATTERY_STATION_IV
	};

	public static final Block[] ALL_TRANSPORT_TUBES = {
		TRANSPORT_TUBE, EXTRACTION_TUBE, FILTERED_EXTRACTION_TUBE, INSERTION_TUBE,
		FILTER_TUBE, ROUND_ROBIN_TUBE, REQUEST_TUBE, PROVIDER_TUBE,
		STACKING_TUBE, TELEPORT_TUBE, VOID_TUBE, PICKUP_TUBE,
		DIRECTIONAL_TUBE, LIMITER_TUBE, REDSTONE_TUBE, SPEED_TUBE,
		HOVER_TUBE, SWITCH_TUBE, DROPPING_TUBE, DYEING_TUBE,
		COLOR_FILTER_TUBE, FLUID_TUBE, STICKY_TUBE
	};

	public static final Block[] ALL_CART_STATIONS = {
		LOADER_LV, LOADER_MV, LOADER_HV, LOADER_EV,
		UNLOADER_LV, UNLOADER_MV, UNLOADER_HV, UNLOADER_EV
	};

	public static final Block[] ALL_FLUX_GENERATORS = {
		FLUX_GENERATOR_LV, FLUX_GENERATOR_MV, FLUX_GENERATOR_HV
	};

	public static final Block[] ALL_REDIRECTORS = {
		REDIRECTOR_MASTER, REDIRECTOR_SLAVE
	};

	public static final Block[] ALL_TANK_VALVES = {
		TANK_VALVE, TANK_VALVE_PUSHING, TANK_VALVE_TELEPORTING
	};

	public static final Block[] ALL_FLUID_PIPES = {
		SMALL_PIPE, CAPACITY_PIPE, PRESSURE_PIPE, DETECTOR_PIPE,
		SPLITTER_PIPE, VOID_PIPE, SIMPLE_FLUID_PUMP, ELECTRIC_FLUID_PUMP
	};

	private Ic2Blocks() {
	}

	private static Map<DyeColor, Block> registerColoredCfWalls() {
		Map<DyeColor, Block> map = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			Block b = register(
				"cf_wall_" + color.getName(),
				Block::new,
				BlockBehaviour.Properties.of()
					.mapColor(color.getMapColor())
					.requiresCorrectToolForDrops()
					.strength(3.0F, 12.0F)
					.sound(SoundType.STONE)
			);
			map.put(color, b);
		}
		return map;
	}

	private static Block registerCable(final CableType type) {
		return register(
			type.id(),
			props -> new Ic2CableBlock(type, props),
			BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_GRAY)
				.strength(0.35F, 1.0F)
				.sound(type.isFullyInsulated() ? SoundType.WOOL : SoundType.METAL)
				.noOcclusion()
		);
	}

	private static Block registerTube(final TubeType type) {
		return register(
			type.id(),
			props -> new Ic2TransportTubeBlock(type, props),
			BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 3.0F).sound(SoundType.METAL).noOcclusion()
		);
	}

	private static Block registerPipe(final PipeType type) {
		return register(
			type.id(),
			props -> new Ic2FluidPipeBlock(type, props),
			BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.2F, 4.0F).sound(SoundType.METAL).noOcclusion()
		);
	}

	private static Block registerChargePad(final Ic2ChargePadBlock.PadTier pt) {
		return register(
			pt.id,
			props -> new Ic2ChargePadBlock(pt, props),
			advancedMachineProps().noOcclusion().lightLevel(st -> st.getValue(Ic2ChargePadBlock.ACTIVE) ? 10 : 2)
		);
	}

	private static Block registerGenerator(final GeneratorType type) {
		return register(
			type.id(),
			props -> new Ic2GeneratorBlock(type, props),
			machineProps().lightLevel(state -> state.getValue(Ic2GeneratorBlock.ACTIVE) && !type.isSolar() ? 10 : 0)
		);
	}

	private static Block registerStorage(final StorageType type) {
		return register(
			type.id(),
			props -> new Ic2StorageBlock(type, props),
			(type == StorageType.BATBOX || type == StorageType.PERSONAL_BATBOX)
				? BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, type.isPersonal() ? 6000.0F : 4.0F).sound(SoundType.WOOD)
				: advancedMachineProps()
		);
	}

	private static Block registerTransformer(final TransformerType type) {
		return register(type.id(), props -> new Ic2TransformerBlock(type, props), machineProps());
	}

	private static Block registerMachine(final Ic2MachineType type) {
		BlockBehaviour.Properties base = (type.isDualSlots() || type.isColossal()) ? advancedMachineProps() : machineProps();
		return register(
			type.id(),
			props -> new Ic2MachineBlock(type, props),
			base.lightLevel(state -> state.getValue(Ic2MachineBlock.ACTIVE) ? 10 : 0)
		);
	}

	private static BlockBehaviour.Properties machineProps() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 6.0F)
			.sound(SoundType.METAL);
	}

	private static BlockBehaviour.Properties advancedMachineProps() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.requiresCorrectToolForDrops()
			.strength(4.5F, 12.0F)
			.sound(SoundType.METAL);
	}

	private static Block register(
		final String name,
		final Function<BlockBehaviour.Properties, Block> factory,
		final BlockBehaviour.Properties properties
	) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, IndustrialReNew.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static void initialize() {
	}
}
