package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import com.okoro4ok.ir.world.level.block.entity.BridgerBlockEntity;
import com.okoro4ok.ir.world.level.block.entity.CrucibleBlockEntity;
import com.okoro4ok.ir.world.level.block.entity.PlacerBlockEntity;
import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

/**
 * Registers block entity types for Industrial ReNew.
 */
public final class ModBlockEntities {
	public static final BlockEntityType<PlacerBlockEntity> PLACER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("placer"),
		FabricBlockEntityTypeBuilder.create(PlacerBlockEntity::new, ModBlocks.PLACER).build()
	);
	public static final BlockEntityType<BridgerBlockEntity> BRIDGER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("bridger"),
		FabricBlockEntityTypeBuilder.create(BridgerBlockEntity::new, ModBlocks.BRIDGER).build()
	);
	public static final BlockEntityType<CrucibleBlockEntity> CRUCIBLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("crucible"),
		FabricBlockEntityTypeBuilder.create(CrucibleBlockEntity::new, ModBlocks.CRUCIBLE).build()
	);
	public static final BlockEntityType<SewingTableBlockEntity> SEWING_TABLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("sewing_table"),
		FabricBlockEntityTypeBuilder.create(SewingTableBlockEntity::new, ModBlocks.SEWING_TABLE).build()
	);

	private ModBlockEntities() {
	}

	public static void initialize() {
		BlockEntityTypes.SIGN.addValidBlock(ModBlocks.RUBBER_SIGN);
		BlockEntityTypes.SIGN.addValidBlock(ModBlocks.RUBBER_WALL_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(ModBlocks.RUBBER_HANGING_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(ModBlocks.RUBBER_WALL_HANGING_SIGN);
	}
}
