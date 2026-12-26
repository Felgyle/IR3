package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.block.Ic2CableBlockEntity;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MassFabricatorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MinerBlockEntity;
import com.felgyle.ir.ic2.block.Ic2PumpBlockEntity;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TeleporterBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TransformerBlockEntity;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import com.felgyle.ir.ic2.reactor.Ic2ReactorChamberBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registers all Stage 1 IC2 Classic block entity types.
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
		FabricBlockEntityTypeBuilder.create(Ic2ReactorChamberBlockEntity::new, Ic2Blocks.REACTOR_CHAMBER).build()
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

	private Ic2BlockEntities() {
	}

	public static void initialize() {
	}
}
