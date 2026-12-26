package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.block.Ic2CableBlockEntity;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TransformerBlockEntity;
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

	private Ic2BlockEntities() {
	}

	public static void initialize() {
	}
}
