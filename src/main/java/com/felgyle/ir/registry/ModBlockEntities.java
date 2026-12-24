package com.felgyle.ir.registry;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.block.LetterBlockEntity;
import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PackageBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.world.level.block.entity.BridgerBlockEntity;
import com.felgyle.ir.world.level.block.entity.CrucibleBlockEntity;
import com.felgyle.ir.world.level.block.entity.PlacerBlockEntity;
import com.felgyle.ir.world.level.block.entity.SewingTableBlockEntity;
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
	public static final BlockEntityType<MailboxBlockEntity> MAILBOX = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("mailbox"),
		FabricBlockEntityTypeBuilder.create(MailboxBlockEntity::new, ModBlocks.MAILBOX).build()
	);
	public static final BlockEntityType<PigeonholeBlockEntity> PIGEONHOLE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("pigeonhole"),
		FabricBlockEntityTypeBuilder.create(
			PigeonholeBlockEntity::new,
			ModBlocks.OAK_PIGEONHOLE,
			ModBlocks.SPRUCE_PIGEONHOLE,
			ModBlocks.BIRCH_PIGEONHOLE,
			ModBlocks.JUNGLE_PIGEONHOLE,
			ModBlocks.ACACIA_PIGEONHOLE,
			ModBlocks.DARK_OAK_PIGEONHOLE,
			ModBlocks.MANGROVE_PIGEONHOLE,
			ModBlocks.CHERRY_PIGEONHOLE,
			ModBlocks.BAMBOO_PIGEONHOLE,
			ModBlocks.CRIMSON_PIGEONHOLE,
			ModBlocks.WARPED_PIGEONHOLE
		).build()
	);
	public static final BlockEntityType<PackageBlockEntity> PACKAGE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("package"),
		FabricBlockEntityTypeBuilder.create(PackageBlockEntity::new, ModBlocks.PACKAGE, ModBlocks.SEALED_PACKAGE).build()
	);
	public static final BlockEntityType<LetterBlockEntity> LETTER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("letter"),
		FabricBlockEntityTypeBuilder.create(LetterBlockEntity::new, ModBlocks.LETTER, ModBlocks.SERVICE_LETTER, ModBlocks.TATTERED_LETTER).build()
	);
	public static final BlockEntityType<com.felgyle.ir.world.level.block.entity.PlushieBlockEntity> PLUSHIE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		IndustrialReNew.id("plushie"),
		FabricBlockEntityTypeBuilder.create(com.felgyle.ir.world.level.block.entity.PlushieBlockEntity::new, ModBlocks.PLUSHIE).build()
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
