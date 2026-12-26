package com.felgyle.ir.ic2;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.block.CableType;
import com.felgyle.ir.ic2.block.GeneratorType;
import com.felgyle.ir.ic2.block.Ic2CableBlock;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlock;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlock;
import com.felgyle.ir.ic2.block.Ic2MachineBlock;
import com.felgyle.ir.ic2.block.Ic2StorageBlock;
import com.felgyle.ir.ic2.block.Ic2TransformerBlock;
import com.felgyle.ir.ic2.block.StorageType;
import com.felgyle.ir.ic2.block.TransformerType;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registers all Stage 1 IC2 Classic blocks (cables, casings, generators, storages, transformers, machines).
 */
public final class Ic2Blocks {
	// Cables (12)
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

	// Casings (2)
	public static final Block MACHINE_BLOCK = register("machine_block", Block::new, machineProps());
	public static final Block ADVANCED_MACHINE_BLOCK = register("advanced_machine_block", Block::new, advancedMachineProps());

	// Generators (8)
	public static final Block GENERATOR = registerGenerator(GeneratorType.GENERATOR);
	public static final Block GEOTHERMAL_GENERATOR = registerGenerator(GeneratorType.GEOTHERMAL);
	public static final Block SOLAR_PANEL = registerGenerator(GeneratorType.SOLAR);
	public static final Block LV_SOLAR_PANEL = registerGenerator(GeneratorType.LV_SOLAR);
	public static final Block MV_SOLAR_PANEL = registerGenerator(GeneratorType.MV_SOLAR);
	public static final Block HV_SOLAR_PANEL = registerGenerator(GeneratorType.HV_SOLAR);
	public static final Block WATER_MILL = registerGenerator(GeneratorType.WATER_MILL);
	public static final Block WIND_MILL = registerGenerator(GeneratorType.WIND_MILL);

	// Energy Storages (3)
	public static final Block BATBOX = registerStorage(StorageType.BATBOX);
	public static final Block MFE = registerStorage(StorageType.MFE);
	public static final Block MFSU = registerStorage(StorageType.MFSU);

	// Transformers (3)
	public static final Block LV_TRANSFORMER = registerTransformer(TransformerType.LV);
	public static final Block MV_TRANSFORMER = registerTransformer(TransformerType.MV);
	public static final Block HV_TRANSFORMER = registerTransformer(TransformerType.HV);

	// Machines (7)
	public static final Block IRON_FURNACE = register("iron_furnace", Ic2IronFurnaceBlock::new, machineProps());
	public static final Block ELECTRIC_FURNACE = registerMachine(Ic2MachineType.ELECTRIC_FURNACE);
	public static final Block MACERATOR = registerMachine(Ic2MachineType.MACERATOR);
	public static final Block EXTRACTOR = registerMachine(Ic2MachineType.EXTRACTOR);
	public static final Block COMPRESSOR = registerMachine(Ic2MachineType.COMPRESSOR);
	public static final Block RECYCLER = registerMachine(Ic2MachineType.RECYCLER);
	public static final Block INDUCTION_FURNACE = registerMachine(Ic2MachineType.INDUCTION_FURNACE);

	public static final Block[] ALL_CABLES = {
		TIN_CABLE, COPPER_CABLE, INSULATED_COPPER_CABLE,
		GOLD_CABLE, INSULATED_GOLD_CABLE, DOUBLE_INSULATED_GOLD_CABLE,
		HV_CABLE, INSULATED_HV_CABLE, TRIPLE_INSULATED_HV_CABLE,
		GLASS_FIBRE_CABLE, DETECTOR_CABLE, SPLITTER_CABLE
	};

	public static final Block[] ALL_GENERATORS = {
		GENERATOR, GEOTHERMAL_GENERATOR,
		SOLAR_PANEL, LV_SOLAR_PANEL, MV_SOLAR_PANEL, HV_SOLAR_PANEL,
		WATER_MILL, WIND_MILL
	};

	public static final Block[] ALL_STORAGES = {BATBOX, MFE, MFSU};
	public static final Block[] ALL_TRANSFORMERS = {LV_TRANSFORMER, MV_TRANSFORMER, HV_TRANSFORMER};
	public static final Block[] ALL_MACHINES = {
		ELECTRIC_FURNACE, MACERATOR, EXTRACTOR, COMPRESSOR, RECYCLER, INDUCTION_FURNACE
	};

	private Ic2Blocks() {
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
			type == StorageType.BATBOX ? BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 4.0F).sound(SoundType.WOOD) : advancedMachineProps()
		);
	}

	private static Block registerTransformer(final TransformerType type) {
		return register(type.id(), props -> new Ic2TransformerBlock(type, props), machineProps());
	}

	private static Block registerMachine(final Ic2MachineType type) {
		BlockBehaviour.Properties base = type.isInduction() ? advancedMachineProps() : machineProps();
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
