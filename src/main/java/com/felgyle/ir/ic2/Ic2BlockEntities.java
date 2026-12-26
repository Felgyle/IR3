package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.armor.Ic2ArmorConfiguratorBlock;
import com.felgyle.ir.ic2.block.Ic2CableBlockEntity;
import com.felgyle.ir.ic2.block.Ic2CropMatronBlock;
import com.felgyle.ir.ic2.block.Ic2ElectrolyzerBlock;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.block.Ic2LuminatorBlock;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MagnetizerBlock;
import com.felgyle.ir.ic2.block.Ic2MassFabricatorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MinerBlockEntity;
import com.felgyle.ir.ic2.block.Ic2PersonalSafeBlock;
import com.felgyle.ir.ic2.block.Ic2PumpBlockEntity;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TeleporterBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TerraformerBlock;
import com.felgyle.ir.ic2.block.Ic2TeslaCoilBlock;
import com.felgyle.ir.ic2.block.Ic2TradeOMatBlock;
import com.felgyle.ir.ic2.block.Ic2TransformerBlockEntity;
import com.felgyle.ir.ic2.crop.Ic2BarrelBlock;
import com.felgyle.ir.ic2.crop.Ic2CropBlockEntity;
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
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import com.felgyle.ir.ic2.reactor.Ic2ReactorChamberBlockEntity;
import com.felgyle.ir.ic2.transport.Ic2FluidPipeBlock;
import com.felgyle.ir.ic2.transport.Ic2TransportTubeBlockEntity;
import com.felgyle.ir.ic2.util.Ic2IndustrialWorktableBlock;
import com.felgyle.ir.ic2.util.Ic2MonitorBlock;
import com.felgyle.ir.ic2.util.Ic2PlayerDetectorBlock;
import com.felgyle.ir.ic2.util.Ic2SpecialtyExtraBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registers ALL IC2 Classic block entity types (Stages 1–8).
 */
public final class Ic2BlockEntities {
	public static final BlockEntityType<Ic2CableBlockEntity> CABLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_cable"),
		FabricBlockEntityTypeBuilder.create(Ic2CableBlockEntity::new, Ic2Blocks.ALL_CABLES).build()
	);
	public static final BlockEntityType<Ic2GeneratorBlockEntity> GENERATOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_generator"),
		FabricBlockEntityTypeBuilder.create(Ic2GeneratorBlockEntity::new, Ic2Blocks.ALL_GENERATORS).build()
	);
	public static final BlockEntityType<Ic2StorageBlockEntity> STORAGE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_storage"),
		FabricBlockEntityTypeBuilder.create(Ic2StorageBlockEntity::new, Ic2Blocks.ALL_STORAGES).build()
	);
	public static final BlockEntityType<Ic2TransformerBlockEntity> TRANSFORMER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_transformer"),
		FabricBlockEntityTypeBuilder.create(Ic2TransformerBlockEntity::new, Ic2Blocks.ALL_TRANSFORMERS).build()
	);
	public static final BlockEntityType<Ic2IronFurnaceBlockEntity> IRON_FURNACE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_iron_furnace"),
		FabricBlockEntityTypeBuilder.create(Ic2IronFurnaceBlockEntity::new, Ic2Blocks.IRON_FURNACE).build()
	);
	public static final BlockEntityType<Ic2MachineBlockEntity> MACHINE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_machine"),
		FabricBlockEntityTypeBuilder.create(Ic2MachineBlockEntity::new, Ic2Blocks.ALL_MACHINES).build()
	);

	// Stage 3 Block Entities
	public static final BlockEntityType<Ic2ReactorBlockEntity> NUCLEAR_REACTOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_nuclear_reactor"),
		FabricBlockEntityTypeBuilder.create(Ic2ReactorBlockEntity::new, Ic2Blocks.NUCLEAR_REACTOR).build()
	);
	public static final BlockEntityType<Ic2ReactorChamberBlockEntity> REACTOR_CHAMBER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_reactor_chamber"),
		FabricBlockEntityTypeBuilder.create(Ic2ReactorChamberBlockEntity::new, Ic2Blocks.REACTOR_CHAMBER, Ic2Blocks.STEAM_REACTOR_CHAMBER).build()
	);
	public static final BlockEntityType<Ic2MassFabricatorBlockEntity> MASS_FABRICATOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_mass_fabricator"),
		FabricBlockEntityTypeBuilder.create(Ic2MassFabricatorBlockEntity::new, Ic2Blocks.MASS_FABRICATOR).build()
	);
	public static final BlockEntityType<Ic2MinerBlockEntity> MINER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_miner"),
		FabricBlockEntityTypeBuilder.create(Ic2MinerBlockEntity::new, Ic2Blocks.MINER).build()
	);
	public static final BlockEntityType<Ic2PumpBlockEntity> PUMP = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_pump"),
		FabricBlockEntityTypeBuilder.create(Ic2PumpBlockEntity::new, Ic2Blocks.PUMP).build()
	);
	public static final BlockEntityType<Ic2TeleporterBlockEntity> TELEPORTER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_teleporter"),
		FabricBlockEntityTypeBuilder.create(Ic2TeleporterBlockEntity::new, Ic2Blocks.TELEPORTER).build()
	);

	// Stage 4 Block Entities
	public static final BlockEntityType<Ic2CropBlockEntity> CROP = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_crop"),
		FabricBlockEntityTypeBuilder.create(Ic2CropBlockEntity::new, Ic2Blocks.CROP_STICKS).build()
	);
	public static final BlockEntityType<Ic2BarrelBlock.Ic2BarrelBlockEntity> BARREL = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_booze_barrel"),
		FabricBlockEntityTypeBuilder.create(Ic2BarrelBlock.Ic2BarrelBlockEntity::new, Ic2Blocks.BOOZE_BARREL).build()
	);
	public static final BlockEntityType<Ic2PersonalSafeBlock.Ic2PersonalSafeBlockEntity> PERSONAL_SAFE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_personal_safe"),
		FabricBlockEntityTypeBuilder.create(Ic2PersonalSafeBlock.Ic2PersonalSafeBlockEntity::new, Ic2Blocks.PERSONAL_SAFE).build()
	);
	public static final BlockEntityType<Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity> TRADE_O_MAT = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_trade_o_mat"),
		FabricBlockEntityTypeBuilder.create(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity::new, Ic2Blocks.TRADE_O_MAT).build()
	);
	public static final BlockEntityType<Ic2MagnetizerBlock.Ic2MagnetizerBlockEntity> MAGNETIZER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_magnetizer"),
		FabricBlockEntityTypeBuilder.create(Ic2MagnetizerBlock.Ic2MagnetizerBlockEntity::new, Ic2Blocks.MAGNETIZER).build()
	);
	public static final BlockEntityType<Ic2LuminatorBlock.Ic2LuminatorBlockEntity> LUMINATOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_luminator"),
		FabricBlockEntityTypeBuilder.create(Ic2LuminatorBlock.Ic2LuminatorBlockEntity::new, Ic2Blocks.LUMINATOR, Ic2Blocks.CONSTRUCTION_LIGHT, Ic2Blocks.ADJUSTABLE_LUMINATOR).build()
	);
	public static final BlockEntityType<Ic2TeslaCoilBlock.Ic2TeslaCoilBlockEntity> TESLA_COIL = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_tesla_coil"),
		FabricBlockEntityTypeBuilder.create(Ic2TeslaCoilBlock.Ic2TeslaCoilBlockEntity::new, Ic2Blocks.TESLA_COIL).build()
	);
	public static final BlockEntityType<Ic2ElectrolyzerBlock.Ic2ElectrolyzerBlockEntity> ELECTROLYZER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_electrolyzer"),
		FabricBlockEntityTypeBuilder.create(Ic2ElectrolyzerBlock.Ic2ElectrolyzerBlockEntity::new, Ic2Blocks.ELECTROLYZER).build()
	);
	public static final BlockEntityType<Ic2TerraformerBlock.Ic2TerraformerBlockEntity> TERRAFORMER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_terraformer"),
		FabricBlockEntityTypeBuilder.create(Ic2TerraformerBlock.Ic2TerraformerBlockEntity::new, Ic2Blocks.TERRAFORMER).build()
	);
	public static final BlockEntityType<Ic2CropMatronBlock.Ic2CropMatronBlockEntity> CROP_MATRON = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("ic2_crop_matron"),
		FabricBlockEntityTypeBuilder.create(Ic2CropMatronBlock.Ic2CropMatronBlockEntity::new, Ic2Blocks.CROP_MATRON).build()
	);

	// Stage 5 Block Entities
	public static final BlockEntityType<Ic2AutoCrafterBlock.Be> AUTO_CRAFTER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_auto_crafter"),
		FabricBlockEntityTypeBuilder.create(Ic2AutoCrafterBlock.Be::new, Ic2Blocks.AUTO_CRAFTER).build()
	);
	public static final BlockEntityType<Ic2ElectricEnchanterBlock.Be> ELECTRIC_ENCHANTER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_electric_enchanter"),
		FabricBlockEntityTypeBuilder.create(Ic2ElectricEnchanterBlock.Be::new, Ic2Blocks.ELECTRIC_ENCHANTER).build()
	);
	public static final BlockEntityType<Ic2ElectricFisherBlock.Be> ELECTRIC_FISHER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_electric_fisher"),
		FabricBlockEntityTypeBuilder.create(Ic2ElectricFisherBlock.Be::new, Ic2Blocks.ELECTRIC_FISHER).build()
	);
	public static final BlockEntityType<Ic2VillagerOMatBlock.Be> VILLAGER_O_MAT = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_villager_o_mat"),
		FabricBlockEntityTypeBuilder.create(Ic2VillagerOMatBlock.Be::new, Ic2Blocks.VILLAGER_O_MAT).build()
	);
	public static final BlockEntityType<Ic2UraniumEnricherBlock.Be> URANIUM_ENRICHER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_uranium_enricher"),
		FabricBlockEntityTypeBuilder.create(Ic2UraniumEnricherBlock.Be::new, Ic2Blocks.URANIUM_ENRICHER).build()
	);
	public static final BlockEntityType<Ic2ChunkloaderBlock.Be> CHUNKLOADER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_chunkloader"),
		FabricBlockEntityTypeBuilder.create(Ic2ChunkloaderBlock.Be::new, Ic2Blocks.CHUNKLOADER).build()
	);
	public static final BlockEntityType<Ic2RocketMinerBlock.Be> ROCKET_MINER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_rocket_miner"),
		FabricBlockEntityTypeBuilder.create(Ic2RocketMinerBlock.Be::new, Ic2Blocks.ROCKET_MINER).build()
	);
	public static final BlockEntityType<Ic2CropHarvesterBlock.Be> CROP_HARVESTER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_crop_harvester"),
		FabricBlockEntityTypeBuilder.create(Ic2CropHarvesterBlock.Be::new, Ic2Blocks.CROP_HARVESTER).build()
	);
	public static final BlockEntityType<Ic2CropLibraryBlock.Be> CROP_LIBRARY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_crop_library"),
		FabricBlockEntityTypeBuilder.create(Ic2CropLibraryBlock.Be::new, Ic2Blocks.CROP_LIBRARY).build()
	);

	// Stage 6 Block Entities
	public static final BlockEntityType<Ic2SteamReactorBlock.Be> STEAM_REACTOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_steam_reactor"),
		FabricBlockEntityTypeBuilder.create(Ic2SteamReactorBlock.Be::new, Ic2Blocks.STEAM_REACTOR).build()
	);
	public static final BlockEntityType<Ic2SteamTurbineBlock.Be> STEAM_TURBINE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_steam_turbine"),
		FabricBlockEntityTypeBuilder.create(Ic2SteamTurbineBlock.Be::new, Ic2Blocks.STEAM_TURBINE).build()
	);
	public static final BlockEntityType<Ic2PlasmafierBlock.Be> PLASMAFIER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_plasmafier"),
		FabricBlockEntityTypeBuilder.create(Ic2PlasmafierBlock.Be::new, Ic2Blocks.PLASMAFIER).build()
	);
	public static final BlockEntityType<Ic2FusionReactorBlock.Be> FUSION_REACTOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_fusion_reactor"),
		FabricBlockEntityTypeBuilder.create(Ic2FusionReactorBlock.Be::new, Ic2Blocks.FUSION_REACTOR).build()
	);
	public static final BlockEntityType<Ic2ChargePadBlock.Be> CHARGE_PAD = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_charge_pad"),
		FabricBlockEntityTypeBuilder.create(Ic2ChargePadBlock.Be::new, Ic2Blocks.ALL_CHARGE_PADS).build()
	);
	public static final BlockEntityType<Ic2ChargingBenchBlock.Be> CHARGING_BENCH = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_charging_bench"),
		FabricBlockEntityTypeBuilder.create(Ic2ChargingBenchBlock.Be::new, Ic2Blocks.ALL_CHARGING_BENCHES).build()
	);
	public static final BlockEntityType<Ic2BatteryStationBlock.Be> BATTERY_STATION = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_battery_station"),
		FabricBlockEntityTypeBuilder.create(Ic2BatteryStationBlock.Be::new, Ic2Blocks.ALL_BATTERY_STATIONS).build()
	);
	public static final BlockEntityType<Ic2EnergyOMatBlock.Be> ENERGY_O_MAT = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_energy_o_mat"),
		FabricBlockEntityTypeBuilder.create(Ic2EnergyOMatBlock.Be::new, Ic2Blocks.ENERGY_O_MAT).build()
	);
	public static final BlockEntityType<Ic2FluidOMatBlock.Be> FLUID_O_MAT = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_fluid_o_mat"),
		FabricBlockEntityTypeBuilder.create(Ic2FluidOMatBlock.Be::new, Ic2Blocks.FLUID_O_MAT).build()
	);
	public static final BlockEntityType<Ic2PersonalTankBlock.Be> PERSONAL_TANK = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_personal_tank"),
		FabricBlockEntityTypeBuilder.create(Ic2PersonalTankBlock.Be::new, Ic2Blocks.PERSONAL_TANK).build()
	);
	public static final BlockEntityType<Ic2ReactorPlannerBlock.Be> REACTOR_PLANNER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_reactor_planner"),
		FabricBlockEntityTypeBuilder.create(Ic2ReactorPlannerBlock.Be::new, Ic2Blocks.REACTOR_PLANNER).build()
	);
	public static final BlockEntityType<Ic2TeleporterHubBlock.Be> TELEPORTER_HUB = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_teleporter_hub"),
		FabricBlockEntityTypeBuilder.create(Ic2TeleporterHubBlock.Be::new, Ic2Blocks.TELEPORTER_HUB).build()
	);

	// Stage 7 Block Entities
	public static final BlockEntityType<Ic2TransportTubeBlockEntity> TRANSPORT_TUBE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_transport_tube"),
		FabricBlockEntityTypeBuilder.create(Ic2TransportTubeBlockEntity::new, Ic2Blocks.ALL_TRANSPORT_TUBES).build()
	);
	public static final BlockEntityType<Ic2FluidPipeBlock.Be> FLUID_PIPE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_fluid_pipe"),
		FabricBlockEntityTypeBuilder.create(Ic2FluidPipeBlock.Be::new, Ic2Blocks.ALL_FLUID_PIPES).build()
	);

	// Stage 8 Block Entities
	public static final BlockEntityType<Ic2ArmorConfiguratorBlock.Be> ARMOR_CONFIGURATOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_armor_configurator"),
		FabricBlockEntityTypeBuilder.create(Ic2ArmorConfiguratorBlock.Be::new, Ic2Blocks.ARMOR_CONFIGURATOR).build()
	);
	public static final BlockEntityType<Ic2IndustrialWorktableBlock.Be> INDUSTRIAL_WORKTABLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_industrial_worktable"),
		FabricBlockEntityTypeBuilder.create(Ic2IndustrialWorktableBlock.Be::new, Ic2Blocks.INDUSTRIAL_WORKTABLE).build()
	);
	public static final BlockEntityType<Ic2PlayerDetectorBlock.Be> PLAYER_DETECTOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_player_detector"),
		FabricBlockEntityTypeBuilder.create(Ic2PlayerDetectorBlock.Be::new, Ic2Blocks.PLAYER_DETECTOR).build()
	);

	// Stages 9-12 Block Entities
	public static final BlockEntityType<Ic2CartEnergyStationBlock.Be> CART_ENERGY_STATION = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_cart_energy_station"),
		FabricBlockEntityTypeBuilder.create(Ic2CartEnergyStationBlock.Be::new, Ic2Blocks.ALL_CART_STATIONS).build()
	);
	public static final BlockEntityType<Ic2FluxGeneratorBlock.Be> FLUX_GENERATOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_flux_generator"),
		FabricBlockEntityTypeBuilder.create(Ic2FluxGeneratorBlock.Be::new, Ic2Blocks.ALL_FLUX_GENERATORS).build()
	);
	public static final BlockEntityType<Ic2RedirectorBlock.Be> REDIRECTOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_redirector"),
		FabricBlockEntityTypeBuilder.create(Ic2RedirectorBlock.Be::new, Ic2Blocks.ALL_REDIRECTORS).build()
	);
	public static final BlockEntityType<Ic2MonitorBlock.Be> MONITOR = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_monitor"),
		FabricBlockEntityTypeBuilder.create(Ic2MonitorBlock.Be::new, Ic2Blocks.MONITOR).build()
	);
	public static final BlockEntityType<Ic2MultiblockTankBlock.Be> MULTIBLOCK_TANK = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_multiblock_tank"),
		FabricBlockEntityTypeBuilder.create(Ic2MultiblockTankBlock.Be::new, Ic2Blocks.ALL_TANK_VALVES).build()
	);
	public static final BlockEntityType<Ic2SpecialtyExtraBlocks.CreativeSourceBe> CREATIVE_SOURCE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_creative_source"),
		FabricBlockEntityTypeBuilder.create(Ic2SpecialtyExtraBlocks.CreativeSourceBe::new, Ic2Blocks.CREATIVE_SOURCE).build()
	);
	public static final BlockEntityType<Ic2SpecialtyExtraBlocks.SoundBeaconBe> SOUND_BEACON = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, IndustrialReNew.id("ic2_sound_beacon"),
		FabricBlockEntityTypeBuilder.create(Ic2SpecialtyExtraBlocks.SoundBeaconBe::new, Ic2Blocks.SOUND_BEACON).build()
	);

	private Ic2BlockEntities() {
	}

	public static void initialize() {
	}
}
