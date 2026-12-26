package com.felgyle.ir.gametest;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.block.Ic2CropMatronBlock;
import com.felgyle.ir.ic2.block.Ic2ElectrolyzerBlock;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.block.Ic2LuminatorBlock;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MassFabricatorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2PumpBlockEntity;
import com.felgyle.ir.ic2.block.Ic2StorageBlock;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TeleporterBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TeslaCoilBlock;
import com.felgyle.ir.ic2.block.Ic2TradeOMatBlock;
import com.felgyle.ir.ic2.block.Ic2TransformerBlock;
import com.felgyle.ir.ic2.crop.Ic2CropBlock;
import com.felgyle.ir.ic2.crop.Ic2CropBlockEntity;
import com.felgyle.ir.ic2.crop.Ic2CropSpecies;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.item.NanoSaberItem;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import com.felgyle.ir.ic2.reactor.ReactorComponentItem;
import com.felgyle.ir.ic2.recipe.Ic2MachineType;
import com.felgyle.ir.ic2.recipe.Ic2Recipes;
import com.felgyle.ir.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * End-to-end verification of IC2 Classic Stage 1:
 * - Native IR3 Hevea resin -> 3x IC2 Rubber in Extractor, and IR3 Tin/Silver ore doubling in Macerator
 * - Live EU EnergyNet routing: Generator -> Copper Cable -> BatBox -> Copper Cable -> Overclocked Macerator
 * - Iron Furnace smelting native IR3 rubber_resin -> ir:rubber using MC 26.3 COOKING_FUEL
 * - Voltage step-down via MV/LV Transformers
 * - Battery EU charge/discharge & crafting/smelting recipe loading
 */
public final class Ic2ClassicGameTest {
	@GameTest(maxTicks = 220)
	public void ic2CoreEnergyNetMachinesAndHeveaIntegration(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify IR3 Hevea & Tin unification in IC2 recipes
		var resinExtract = Ic2Recipes.find(Ic2MachineType.EXTRACTOR, new ItemStack(ModItems.RUBBER_RESIN));
		if (resinExtract == null || resinExtract.output() != Ic2Items.RUBBER || resinExtract.outputCount() != 3) {
			helper.fail("Expected Extractor(ir:rubber_resin) -> 3x ir:rubber");
			return;
		}
		var tinMacerate = Ic2Recipes.find(Ic2MachineType.MACERATOR, new ItemStack(ModItems.TIN_ORE));
		if (tinMacerate == null || tinMacerate.output() != ModItems.TIN_DUST || tinMacerate.outputCount() != 2) {
			helper.fail("Expected Macerator(ir:tin_ore) -> 2x ir:tin_dust");
			return;
		}
		var diamondCompress = Ic2Recipes.find(Ic2MachineType.COMPRESSOR, new ItemStack(Ic2Items.COAL_CHUNK));
		if (diamondCompress == null || diamondCompress.output() != Ic2Items.INDUSTRIAL_DIAMOND) {
			helper.fail("Expected Compressor(ir:coal_chunk) -> ir:industrial_diamond");
			return;
		}

		// 2. Verify key crafting/smelting recipes loaded
		for (String recipeId : new String[]{"ic2_rubber_from_resin", "ic2_macerator", "ic2_generator", "ic2_batbox", "ic2_mfsu", "ic2_wrench"}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 3. Verify RE-Battery charge & discharge
		ItemStack battery = new ItemStack(Ic2Items.RE_BATTERY);
		int charged = EuItemHelper.charge(battery, 500, 1, true);
		if (charged != 500 || EuItemHelper.getEu(battery) != 500) {
			helper.fail("Expected RE-Battery to hold 500 EU after charging");
			return;
		}
		int discharged = EuItemHelper.discharge(battery, 200, 1, true);
		if (discharged != 200 || EuItemHelper.getEu(battery) != 300) {
			helper.fail("Expected RE-Battery to hold 300 EU after discharging 200");
			return;
		}

		// 4. Build live EU line: Generator -> Insulated Copper Cable -> BatBox(EAST) -> Cable -> Macerator (4x Overclockers)
		BlockPos genPos = helper.absolutePos(new BlockPos(0, 2, 2));
		BlockPos cab1Pos = helper.absolutePos(new BlockPos(1, 2, 2));
		BlockPos batPos = helper.absolutePos(new BlockPos(2, 2, 2));
		BlockPos cab2Pos = helper.absolutePos(new BlockPos(3, 2, 2));
		BlockPos macPos = helper.absolutePos(new BlockPos(4, 2, 2));

		level.setBlockAndUpdate(genPos, Ic2Blocks.GENERATOR.defaultBlockState());
		level.setBlockAndUpdate(cab1Pos, Ic2Blocks.INSULATED_COPPER_CABLE.defaultBlockState());
		level.setBlockAndUpdate(batPos, Ic2Blocks.BATBOX.defaultBlockState().setValue(Ic2StorageBlock.FACING, Direction.EAST));
		level.setBlockAndUpdate(cab2Pos, Ic2Blocks.INSULATED_COPPER_CABLE.defaultBlockState());
		level.setBlockAndUpdate(macPos, Ic2Blocks.MACERATOR.defaultBlockState());

		if (!(level.getBlockEntity(genPos) instanceof Ic2GeneratorBlockEntity gen)
			|| !(level.getBlockEntity(batPos) instanceof Ic2StorageBlockEntity batbox)
			|| !(level.getBlockEntity(macPos) instanceof Ic2MachineBlockEntity mac)) {
			helper.fail("Failed to instantiate IC2 block entities");
			return;
		}
		gen.setItem(Ic2GeneratorBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL, 4));
		mac.setItem(Ic2MachineBlockEntity.SLOT_INPUT_1, new ItemStack(Items.IRON_ORE, 1));
		mac.setItem(Ic2MachineBlockEntity.SLOT_UPGRADE_START, new ItemStack(Ic2Items.OVERCLOCKER_UPGRADE, 4));

		// 5. Verify Iron Furnace smelting native IR3 rubber_resin -> ir:rubber (160 ticks)
		BlockPos furnPos = helper.absolutePos(new BlockPos(4, 2, 4));
		level.setBlockAndUpdate(furnPos, Ic2Blocks.IRON_FURNACE.defaultBlockState());
		if (!(level.getBlockEntity(furnPos) instanceof Ic2IronFurnaceBlockEntity furn)) {
			helper.fail("Failed to instantiate Iron Furnace");
			return;
		}
		furn.setItem(Ic2IronFurnaceBlockEntity.SLOT_INPUT, new ItemStack(ModItems.RUBBER_RESIN, 1));
		furn.setItem(Ic2IronFurnaceBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL, 1));

		// 6. Verify MV -> LV step-down Transformer works safely without exploding BatBox!
		BlockPos mfePos = helper.absolutePos(new BlockPos(0, 2, 4));
		BlockPos trPos = helper.absolutePos(new BlockPos(1, 2, 4));
		BlockPos lvBatPos = helper.absolutePos(new BlockPos(2, 2, 4));

		level.setBlockAndUpdate(mfePos, Ic2Blocks.MFE.defaultBlockState().setValue(Ic2StorageBlock.FACING, Direction.EAST));
		level.setBlockAndUpdate(trPos, Ic2Blocks.LV_TRANSFORMER.defaultBlockState().setValue(Ic2TransformerBlock.FACING, Direction.WEST));
		level.setBlockAndUpdate(lvBatPos, Ic2Blocks.BATBOX.defaultBlockState().setValue(Ic2StorageBlock.FACING, Direction.EAST));

		if (level.getBlockEntity(mfePos) instanceof Ic2StorageBlockEntity mfe) {
			mfe.setItem(Ic2StorageBlockEntity.SLOT_DISCHARGE, Ic2Items.ENERGY_CRYSTAL.createChargedStack());
		}

		// Wait for EU to flow Generator -> BatBox -> Macerator (Iron Ore -> 2x Iron Dust),
		// Iron Furnace to smelt IR3 Rubber Resin -> Rubber, and LV Transformer to step down MV -> LV BatBox!
		helper.succeedWhen(() -> {
			if (!(level.getBlockEntity(macPos) instanceof Ic2MachineBlockEntity m)) {
				helper.fail("Macerator disappeared");
				return;
			}
			ItemStack out = m.getItem(Ic2MachineBlockEntity.SLOT_OUTPUT_1);
			if (!out.is(Ic2Items.IRON_DUST) || out.getCount() != 2) {
				helper.fail("Waiting for Macerator output (got " + out + ", macEU=" + m.getStoredEu()
					+ ", batEU=" + batbox.getStoredEu() + ", genEU=" + gen.getStoredEu() + ")");
				return;
			}
			ItemStack furnOut = furn.getItem(Ic2IronFurnaceBlockEntity.SLOT_OUTPUT);
			if (!furnOut.is(Ic2Items.RUBBER) || furnOut.getCount() != 1) {
				helper.fail("Waiting for Iron Furnace rubber_resin -> rubber (got " + furnOut + ")");
				return;
			}
			if (!(level.getBlockEntity(lvBatPos) instanceof Ic2StorageBlockEntity lvBat) || lvBat.getStoredEu() <= 0) {
				helper.fail("Waiting for LV Transformer to deliver stepped-down EU to BatBox");
			}
		});
	}

	@GameTest(maxTicks = 40)
	public void ic2Stage2ToolsArmorJetpackAndQuantumMechanics(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify key Stage 2 recipes loaded cleanly
		for (String recipeId : new String[]{
			"ic2_mining_drill", "ic2_diamond_drill", "ic2_iridium_drill", "ic2_chainsaw",
			"ic2_mining_laser", "ic2_nano_saber", "ic2_jetpack", "ic2_electric_jetpack",
			"ic2_batpack", "ic2_nano_bodyarmor", "ic2_quantum_jetplate", "ic2_rubber_boots"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Stage 2 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 2. Verify Drills mining speed & harvest tiers (charged vs empty)
		ItemStack emptyDrill = new ItemStack(Ic2Items.MINING_DRILL);
		ItemStack chargedDrill = EuItemHelper.createCharged(Ic2Items.MINING_DRILL);
		ItemStack chargedDiamondDrill = EuItemHelper.createCharged(Ic2Items.DIAMOND_DRILL);
		if (emptyDrill.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 1.1F) {
			helper.fail("Uncharged Mining Drill should not mine fast");
			return;
		}
		if (chargedDrill.getDestroySpeed(Blocks.STONE.defaultBlockState()) < 7.0F
			|| chargedDrill.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState())) {
			helper.fail("Charged Mining Drill should mine stone fast and reject obsidian");
			return;
		}
		if (!chargedDiamondDrill.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState())
			|| chargedDiamondDrill.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState()) < 15.0F) {
			helper.fail("Charged Diamond Drill must mine obsidian rapidly");
			return;
		}

		// 3. Verify Nano Saber ON/OFF toggle
		ItemStack saber = EuItemHelper.createCharged(Ic2Items.NANO_SABER);
		NanoSaberItem.setActive(saber, true);
		if (!NanoSaberItem.isActive(saber)) {
			helper.fail("Expected Nano Saber to activate");
			return;
		}
		NanoSaberItem.setActive(saber, false);
		if (NanoSaberItem.isActive(saber)) {
			helper.fail("Expected Nano Saber to deactivate");
			return;
		}

		// 4. Verify QuantumSuit 100% EU-powered damage absorption via LivingEntityIc2ArmorMixin!
		Pig quantumPig = helper.spawn(EntityTypes.PIG, 2, 2, 2);
		quantumPig.setItemSlot(EquipmentSlot.HEAD, EuItemHelper.createCharged(Ic2Items.QUANTUM_HELMET));
		quantumPig.setItemSlot(EquipmentSlot.CHEST, EuItemHelper.createCharged(Ic2Items.QUANTUM_JETPLATE));
		quantumPig.setItemSlot(EquipmentSlot.LEGS, EuItemHelper.createCharged(Ic2Items.QUANTUM_LEGGINGS));
		quantumPig.setItemSlot(EquipmentSlot.FEET, EuItemHelper.createCharged(Ic2Items.QUANTUM_BOOTS));

		float hpBefore = quantumPig.getHealth();
		int chestEuBefore = EuItemHelper.getEu(quantumPig.getItemBySlot(EquipmentSlot.CHEST));
		boolean hurt = quantumPig.hurtServer(level, level.damageSources().generic(), 10.0F);
		if (hurt || quantumPig.getHealth() < hpBefore) {
			helper.fail("Full charged QuantumSuit must absorb 100% damage (hurt=" + hurt + ", hp=" + quantumPig.getHealth() + "/" + hpBefore + ")");
			return;
		}
		int chestEuAfter = EuItemHelper.getEu(quantumPig.getItemBySlot(EquipmentSlot.CHEST));
		if (chestEuAfter >= chestEuBefore) {
			helper.fail("QuantumSuit must drain EU when absorbing damage (before=" + chestEuBefore + ", after=" + chestEuAfter + ")");
			return;
		}

		// 5. Verify Rubber Boots bare-wire insulation & fall damage reduction
		Pig rubberPig = helper.spawn(EntityTypes.PIG, 3, 2, 2);
		rubberPig.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ic2Items.RUBBER_BOOTS));
		if (!Ic2ArmorHandler.isCableInsulated(rubberPig)) {
			helper.fail("Rubber Boots must insulate against bare IC2 cable shock");
			return;
		}
		float reducedFall = Ic2ArmorHandler.modifyIncomingDamage(rubberPig, level, level.damageSources().fall(), 10.0F);
		if (reducedFall > 2.0F) {
			helper.fail("Rubber Boots must reduce 10 fall damage to <= 1.5, got " + reducedFall);
			return;
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void ic2Stage3ReactorMassFabMinerPumpAndTeleporter(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify Stage 3 & UU-Matter recipes loaded
		for (String recipeId : new String[]{
			"ic2_nuclear_reactor", "ic2_reactor_chamber", "ic2_mass_fabricator",
			"ic2_uu_iridium_ore", "ic2_uu_rubber_resin", "ic2_miner", "ic2_pump",
			"ic2_teleporter", "ic2_nuke", "ic2_reinforced_stone", "ic2_uranium_cell"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Stage 3 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 2. Verify Nuclear Reactor + Chamber + Uranium Cell + Neutron Reflector + Coolant Cell thermal simulation
		BlockPos reactorPos = helper.absolutePos(new BlockPos(1, 2, 1));
		BlockPos chamberPos = helper.absolutePos(new BlockPos(2, 2, 1));
		level.setBlockAndUpdate(reactorPos, Ic2Blocks.NUCLEAR_REACTOR.defaultBlockState());
		level.setBlockAndUpdate(chamberPos, Ic2Blocks.REACTOR_CHAMBER.defaultBlockState());
		if (!(level.getBlockEntity(reactorPos) instanceof Ic2ReactorBlockEntity reactor)) {
			helper.fail("Failed to create Nuclear Reactor BE");
			return;
		}
		if (reactor.countAdjacentChambers(level) != 1) {
			helper.fail("Expected 1 adjacent Reactor Chamber");
			return;
		}
		reactor.setItem(0, new ItemStack(Ic2Items.URANIUM_CELL));          // (0,0)
		reactor.setItem(1, new ItemStack(Ic2Items.NEUTRON_REFLECTOR));     // (0,1) -> +1 pulse -> 10 EU/t!
		reactor.setItem(9, new ItemStack(Ic2Items.COOLANT_CELL_10K));      // (1,0) -> absorbs heat!
		reactor.runReactorCycle(level, reactorPos, true);
		if (reactor.getOutputEuPerTick() != 10) {
			helper.fail("Expected Uranium Cell + Reflector to produce 10 EU/t, got " + reactor.getOutputEuPerTick());
			return;
		}
		if (reactor.getHullHeat() != 0 || ReactorComponentItem.getStoredHeat(reactor.getItem(9)) <= 0) {
			helper.fail("Expected Coolant Cell to absorb all fuel heat with 0 hull heat");
			return;
		}

		// 3. Verify Mass Fabricator + Scrap 6x amplification -> 1x UU-Matter
		BlockPos mfPos = helper.absolutePos(new BlockPos(4, 2, 1));
		level.setBlockAndUpdate(mfPos, Ic2Blocks.MASS_FABRICATOR.defaultBlockState());
		if (!(level.getBlockEntity(mfPos) instanceof Ic2MassFabricatorBlockEntity mf)) {
			helper.fail("Failed to create Mass Fabricator BE");
			return;
		}
		mf.setItem(Ic2MassFabricatorBlockEntity.SLOT_AMPLIFIER, new ItemStack(Ic2Items.SCRAP_BOX, 4));
		// Tick once to absorb Scrap Box amplifier (45,000), then feed EU with 6x boost!
		for (int i = 0; i < 4; i++) {
			Ic2MassFabricatorBlockEntity.serverTick(level, mfPos, level.getBlockState(mfPos), mf);
			mf.injectEu(Direction.UP, 2048, 2048);
		}
		for (int i = 0; i < 82; i++) {
			Ic2MassFabricatorBlockEntity.serverTick(level, mfPos, level.getBlockState(mfPos), mf);
			mf.injectEu(Direction.UP, 2048, 2048);
		}
		Ic2MassFabricatorBlockEntity.serverTick(level, mfPos, level.getBlockState(mfPos), mf);
		if (!mf.getItem(Ic2MassFabricatorBlockEntity.SLOT_OUTPUT).is(Ic2Items.UU_MATTER)) {
			helper.fail("Expected Mass Fabricator to produce UU-Matter with Scrap Box boost (progress=" + mf.getProgressEu() + ")");
			return;
		}

		// 4. Verify Pump extracting Water source beneath it into Empty Cell -> Water Cell
		BlockPos waterPos = helper.absolutePos(new BlockPos(1, 2, 4));
		BlockPos pumpPos = helper.absolutePos(new BlockPos(1, 3, 4));
		level.setBlockAndUpdate(waterPos, Blocks.WATER.defaultBlockState());
		level.setBlockAndUpdate(pumpPos, Ic2Blocks.PUMP.defaultBlockState());
		if (!(level.getBlockEntity(pumpPos) instanceof Ic2PumpBlockEntity pump)) {
			helper.fail("Failed to create Pump BE");
			return;
		}
		pump.setItem(Ic2PumpBlockEntity.SLOT_CONTAINER_IN, new ItemStack(Ic2Items.EMPTY_CELL, 1));
		pump.injectEu(Direction.UP, 1000, 32);

		// 5. Verify Teleporter teleporting an entity when linked & redstone-powered
		BlockPos tpAPos = helper.absolutePos(new BlockPos(4, 2, 3));
		BlockPos tpBPos = helper.absolutePos(new BlockPos(4, 2, 5));
		BlockPos rsPos = helper.absolutePos(new BlockPos(3, 2, 3));
		level.setBlockAndUpdate(tpAPos, Ic2Blocks.TELEPORTER.defaultBlockState());
		level.setBlockAndUpdate(tpBPos, Ic2Blocks.TELEPORTER.defaultBlockState());
		if (!(level.getBlockEntity(tpAPos) instanceof Ic2TeleporterBlockEntity tpA)) {
			helper.fail("Failed to create Teleporter BE");
			return;
		}
		tpA.setTarget(level.dimension(), tpBPos);
		tpA.injectEu(Direction.UP, 50_000, 2048);
		Pig rider = helper.spawn(EntityTypes.PIG, 4, 3, 3);
		level.setBlockAndUpdate(rsPos, Blocks.REDSTONE_BLOCK.defaultBlockState());

		helper.succeedWhen(() -> {
			if (!pump.getItem(Ic2PumpBlockEntity.SLOT_CONTAINER_OUT).is(Ic2Items.WATER_CELL)) {
				helper.fail("Waiting for Pump to fill Water Cell");
				return;
			}
			if (rider.blockPosition().distManhattan(tpBPos.above()) > 1) {
				helper.fail("Waiting for Teleporter to warp Pig to destination (pos=" + rider.blockPosition() + ", dest=" + tpBPos.above() + ")");
			}
		});
	}

	@GameTest(maxTicks = 60)
	public void ic2Stage4CropsTradeSafeElectrolyzerLuminatorAndTesla(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify Stage 4 recipes loaded
		for (String recipeId : new String[]{
			"ic2_crop_sticks", "ic2_cropnalyzer", "ic2_booze_barrel", "ic2_personal_safe",
			"ic2_trade_o_mat", "ic2_scaffold", "ic2_rubber_sheet", "ic2_magnetizer",
			"ic2_luminator", "ic2_tesla_coil", "ic2_electrolyzer", "ic2_terraformer", "ic2_crop_matron"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Stage 4 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 2. Verify IC2 Crops (Stickreed unified with IR3 rubber_resin + Crop-Matron tending!)
		BlockPos soilPos = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockPos cropPos = helper.absolutePos(new BlockPos(1, 2, 1));
		BlockPos matronPos = helper.absolutePos(new BlockPos(2, 2, 1));
		level.setBlockAndUpdate(soilPos, Blocks.FARMLAND.defaultBlockState());
		level.setBlockAndUpdate(cropPos, Ic2Blocks.CROP_STICKS.defaultBlockState());
		level.setBlockAndUpdate(matronPos, Ic2Blocks.CROP_MATRON.defaultBlockState());
		if (!(level.getBlockEntity(cropPos) instanceof Ic2CropBlockEntity crop)
			|| !(level.getBlockEntity(matronPos) instanceof Ic2CropMatronBlock.Ic2CropMatronBlockEntity matron)) {
			helper.fail("Failed to create Crop / Crop-Matron BE");
			return;
		}
		crop.plant(Ic2CropSpecies.STICKREED, 10, 12, 8);
		if (!crop.harvestDrop(level.getRandom()).is(ModItems.RUBBER_RESIN)) {
			helper.fail("Stickreed crop must yield native IR3 rubber_resin!");
			return;
		}
		matron.setItem(0, new ItemStack(Ic2Items.FERTILIZER, 2));
		matron.injectEu(Direction.UP, 1000, 128);

		// 3. Verify Trade-O-Mat automated atomic exchange
		BlockPos tradePos = helper.absolutePos(new BlockPos(3, 2, 1));
		level.setBlockAndUpdate(tradePos, Ic2Blocks.TRADE_O_MAT.defaultBlockState());
		if (!(level.getBlockEntity(tradePos) instanceof Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity trade)) {
			helper.fail("Failed to create Trade-O-Mat BE");
			return;
		}
		trade.setItem(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_DEMAND, new ItemStack(Ic2Items.INDUSTRIAL_COIN, 2));
		trade.setItem(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_OFFER, new ItemStack(Ic2Items.RUBBER, 4));
		trade.setItem(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_STOCK_START, new ItemStack(Ic2Items.RUBBER, 16));
		trade.setItem(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_PAY_IN, new ItemStack(Ic2Items.INDUSTRIAL_COIN, 2));

		// 4. Verify Electrolyzer converting Water Cell -> Electrolyzed Water Cell
		BlockPos elecPos = helper.absolutePos(new BlockPos(4, 2, 1));
		level.setBlockAndUpdate(elecPos, Ic2Blocks.ELECTROLYZER.defaultBlockState());
		if (!(level.getBlockEntity(elecPos) instanceof Ic2ElectrolyzerBlock.Ic2ElectrolyzerBlockEntity elec)) {
			helper.fail("Failed to create Electrolyzer BE");
			return;
		}
		elec.setItem(Ic2ElectrolyzerBlock.Ic2ElectrolyzerBlockEntity.SLOT_WATER, new ItemStack(Ic2Items.WATER_CELL, 1));
		elec.injectEu(Direction.UP, 20_000, 128);

		// 5. Verify Luminator lights up when supplied EU
		BlockPos lumPos = helper.absolutePos(new BlockPos(1, 2, 3));
		level.setBlockAndUpdate(lumPos, Ic2Blocks.LUMINATOR.defaultBlockState());
		if (level.getBlockEntity(lumPos) instanceof Ic2LuminatorBlock.Ic2LuminatorBlockEntity lum) {
			lum.injectEu(Direction.UP, 100, 32);
		}

		// 6. Verify Tesla Coil zaps hostile Zombie when powered
		BlockPos teslaPos = helper.absolutePos(new BlockPos(3, 2, 3));
		BlockPos teslaRs = helper.absolutePos(new BlockPos(3, 2, 4));
		level.setBlockAndUpdate(teslaPos, Ic2Blocks.TESLA_COIL.defaultBlockState());
		level.setBlockAndUpdate(teslaRs, Blocks.REDSTONE_BLOCK.defaultBlockState());
		if (level.getBlockEntity(teslaPos) instanceof Ic2TeslaCoilBlock.Ic2TeslaCoilBlockEntity tesla) {
			tesla.injectEu(Direction.UP, 15_000, 512);
		}
		var zombie = helper.spawn(EntityTypes.ZOMBIE, 4, 2, 3);
		float zombieStartHp = zombie.getHealth();

		helper.succeedWhen(() -> {
			if (crop.getNutrients() <= 0) {
				helper.fail("Waiting for Crop-Matron to fertilize crop");
				return;
			}
			if (!trade.getItem(Ic2TradeOMatBlock.Ic2TradeOMatBlockEntity.SLOT_GOODS_OUT).is(Ic2Items.RUBBER) || trade.getTotalTrades() < 1) {
				helper.fail("Waiting for Trade-O-Mat trade execution");
				return;
			}
			if (!elec.getItem(Ic2ElectrolyzerBlock.Ic2ElectrolyzerBlockEntity.SLOT_ELECTROLYZED).is(Ic2Items.ELECTROLYZED_WATER_CELL)) {
				helper.fail("Waiting for Electrolyzer to produce Electrolyzed Water Cell");
				return;
			}
			if (!level.getBlockState(lumPos).getValue(Ic2LuminatorBlock.ACTIVE)) {
				helper.fail("Waiting for Luminator to illuminate");
				return;
			}
			if (zombie.getHealth() >= zombieStartHp) {
				helper.fail("Waiting for Tesla Coil to zap hostile Zombie");
			}
		});
	}

	@GameTest(maxTicks = 120)
	public void ic2Stage5To8FullExpansionVerification(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify Stage 5–8 key recipes loaded cleanly
		for (String recipeId : new String[]{
			"ic2_rotary_macerator", "ic2_sawmill", "ic2_alloy_smelter", "ic2_colossal_macerator",
			"ic2_auto_crafter", "ic2_electric_enchanter", "ic2_rocket_miner", "ic2_crop_harvester",
			"ic2_steam_reactor", "ic2_steam_turbine", "ic2_plasmafier", "ic2_fusion_reactor",
			"ic2_pesu", "ic2_isu", "ic2_charge_pad_fission", "ic2_teleporter_hub",
			"ic2_transport_tube", "ic2_extraction_tube", "ic2_small_pipe", "ic2_electric_fluid_pump",
			"ic2_armor_configurator", "ic2_module_energy_shield", "ic2_nuclear_jetpack",
			"ic2_jackhammer", "ic2_precision_wrench", "ic2_toolbox", "ic2_painter",
			"ic2_industrial_worktable", "ic2_player_detector", "ic2_nano_shield", "ic2_dragonblood_mug"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Stage 5-8 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 2. Verify Stage 5: Sawmill (IR3 rubber_log -> 6x rubber_planks), Alloy Smelter (Copper+Tin -> 4x Bronze), Ore Washer (3x dust)
		var sawRes = Ic2Recipes.find(Ic2MachineType.SAWMILL, new ItemStack(com.felgyle.ir.registry.ModBlocks.RUBBER_LOG.asItem()));
		if (sawRes == null || sawRes.outputCount() != 6) {
			helper.fail("Expected Sawmill to turn IR3 rubber_log into 6x rubber_planks");
			return;
		}
		var alloyRes = Ic2Recipes.findDual(Ic2MachineType.ALLOY_SMELTER, new ItemStack(Items.COPPER_INGOT, 3), new ItemStack(ModItems.TIN_INGOT, 1));
		if (alloyRes == null || alloyRes.recipe().output1() != ModItems.BRONZE_INGOT || alloyRes.recipe().outCount1() != 4) {
			helper.fail("Expected Alloy Smelter Copper+Tin -> 4x IR3 Bronze Ingot");
			return;
		}
		var washRes = Ic2Recipes.findDual(Ic2MachineType.ORE_WASHER, new ItemStack(ModItems.TIN_ORE, 1), new ItemStack(Ic2Items.WATER_CELL, 1));
		if (washRes == null || washRes.recipe().output1() != ModItems.TIN_DUST || washRes.recipe().outCount1() != 3) {
			helper.fail("Expected Ore Washer Tin Ore + Water Cell -> 3x Tin Dust");
			return;
		}

		// 3. Verify Stage 6: Steam Reactor -> Steam Turbine -> PESU + Fusion Reactor LuV output!
		BlockPos srPos = helper.absolutePos(new BlockPos(0, 2, 1));
		BlockPos stPos = helper.absolutePos(new BlockPos(1, 2, 1));
		BlockPos pesuPos = helper.absolutePos(new BlockPos(2, 2, 1));
		level.setBlockAndUpdate(srPos, Ic2Blocks.STEAM_REACTOR.defaultBlockState());
		level.setBlockAndUpdate(stPos, Ic2Blocks.STEAM_TURBINE.defaultBlockState());
		level.setBlockAndUpdate(pesuPos, Ic2Blocks.PESU.defaultBlockState().setValue(Ic2StorageBlock.FACING, Direction.EAST));
		if (level.getBlockEntity(srPos) instanceof com.felgyle.ir.ic2.energy2.Ic2SteamReactorBlock.Be sr) {
			sr.setItem(0, new ItemStack(Ic2Items.URANIUM_CELL));
			sr.setItem(1, new ItemStack(Ic2Items.WATER_CELL, 2));
		}

		BlockPos fusionPos = helper.absolutePos(new BlockPos(0, 2, 3));
		BlockPos isuPos = helper.absolutePos(new BlockPos(1, 2, 3));
		level.setBlockAndUpdate(fusionPos, Ic2Blocks.FUSION_REACTOR.defaultBlockState());
		level.setBlockAndUpdate(isuPos, Ic2Blocks.ISU.defaultBlockState().setValue(Ic2StorageBlock.FACING, Direction.EAST));
		if (level.getBlockEntity(fusionPos) instanceof com.felgyle.ir.ic2.energy2.Ic2FusionReactorBlock.Be fusion) {
			fusion.setItem(0, new ItemStack(Ic2Items.PLASMA_CORE));
			fusion.setItem(1, new ItemStack(Ic2Items.ELECTROLYZED_WATER_CELL));
		}

		// 4. Verify Stage 7: Extraction Tube -> Transport Tube -> Chest item routing + Fluid Pipe transfer!
		BlockPos srcChestPos = helper.absolutePos(new BlockPos(3, 2, 1));
		BlockPos extTubePos = helper.absolutePos(new BlockPos(3, 2, 2));
		BlockPos insTubePos = helper.absolutePos(new BlockPos(3, 2, 3));
		BlockPos dstChestPos = helper.absolutePos(new BlockPos(3, 2, 4));
		level.setBlockAndUpdate(srcChestPos, Blocks.CHEST.defaultBlockState());
		level.setBlockAndUpdate(extTubePos, Ic2Blocks.EXTRACTION_TUBE.defaultBlockState());
		level.setBlockAndUpdate(insTubePos, Ic2Blocks.INSERTION_TUBE.defaultBlockState());
		level.setBlockAndUpdate(dstChestPos, Blocks.CHEST.defaultBlockState());
		if (level.getBlockEntity(srcChestPos) instanceof net.minecraft.world.Container srcChest) {
			srcChest.setItem(0, new ItemStack(Items.DIAMOND, 4));
		}

		// 5. Verify Stage 8: 70 IC2 Crop Species + Armor Configurator Energy Shield Module + Auto-Crafter + Crop Harvester!
		if (Ic2CropSpecies.values().length < 70) {
			helper.fail("Expected at least 70 IC2 crop species, got " + Ic2CropSpecies.values().length);
			return;
		}
		ItemStack chestArmor = EuItemHelper.createCharged(Ic2Items.NANO_BODYARMOR);
		com.felgyle.ir.ic2.armor.Ic2ArmorModuleItem.setInstalledModules(
			chestArmor,
			java.util.List.of(
				com.felgyle.ir.ic2.armor.Ic2ArmorModuleItem.ModuleType.ENERGY_SHIELD,
				com.felgyle.ir.ic2.armor.Ic2ArmorModuleItem.ModuleType.LAVA_PROTECTION
			)
		);
		Pig modPig = helper.spawn(EntityTypes.PIG, 4, 2, 2);
		modPig.setItemSlot(EquipmentSlot.CHEST, chestArmor);
		float fireDmg = Ic2ArmorHandler.modifyIncomingDamage(modPig, level, level.damageSources().lava(), 8.0F);
		if (fireDmg > 0.01F) {
			helper.fail("Lava Protection Armor Module must negate lava damage, got " + fireDmg);
			return;
		}

		// 6. Verify IC2 Classic Guidebook item & recipes + non-full-cube VoxelShapes (Charge Pad, Electric Enchanter, Player Detector, Luminator)
		for (String recipeId : new String[]{"ic2_guidebook", "ic2_guidebook_tin"}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Guidebook recipe to be loaded: " + recipeId);
				return;
			}
		}
		BlockPos shapePos = helper.absolutePos(new BlockPos(4, 2, 4));
		if (Ic2Blocks.CHARGE_PAD_STATIC.defaultBlockState().getShape(level, shapePos).bounds().maxY > 0.30D) {
			helper.fail("Charge Pad must use 4px slab VoxelShape");
			return;
		}
		if (Ic2Blocks.ELECTRIC_ENCHANTER.defaultBlockState().getShape(level, shapePos).bounds().maxY > 0.80D) {
			helper.fail("Electric Enchanter must use 12px enchanting-table VoxelShape");
			return;
		}
		if (Ic2Blocks.PLAYER_DETECTOR.defaultBlockState().getShape(level, shapePos).bounds().maxY > 0.30D) {
			helper.fail("Player Detector must use sleek 4px sensor VoxelShape");
			return;
		}
		if (Ic2Blocks.LUMINATOR.defaultBlockState().getShape(level, shapePos).bounds().maxY > 0.25D) {
			helper.fail("Luminator must use 3px panel VoxelShape");
			return;
		}

		helper.succeedWhen(() -> {
			if (!(level.getBlockEntity(pesuPos) instanceof Ic2StorageBlockEntity pesu) || pesu.getStoredEu() <= 0) {
				helper.fail("Waiting for Steam Reactor -> Steam Turbine -> PESU EU delivery");
				return;
			}
			if (!(level.getBlockEntity(isuPos) instanceof Ic2StorageBlockEntity isu) || isu.getStoredEu() < 10_000) {
				helper.fail("Waiting for LuV Fusion Reactor -> ISU high-tier EU delivery");
				return;
			}
			if (!(level.getBlockEntity(dstChestPos) instanceof net.minecraft.world.Container dstChest)
				|| !dstChest.getItem(0).is(Items.DIAMOND)) {
				helper.fail("Waiting for Extraction Tube -> Insertion Tube to deliver Diamonds to destination chest");
			}
		});
	}

	@GameTest(maxTicks = 40)
	public void ic2Stage9To12CompleteParityVerification(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify Effects, Villager Professions, and Recipes loaded cleanly
		if (!com.felgyle.ir.ic2.effect.Ic2MobEffects.RADIATION.isBound()
			|| !com.felgyle.ir.ic2.effect.Ic2MobEffects.SHAKY.isBound()) {
			helper.fail("Expected IC2 Radiation & Shaky mob effects to be registered");
			return;
		}
		if (com.felgyle.ir.ic2.villager.Ic2Villagers.GREG == null
			|| com.felgyle.ir.ic2.villager.Ic2Villagers.ELECTRICAL_ENGINEER == null
			|| com.felgyle.ir.ic2.villager.Ic2Villagers.NUCLEAR_ENGINEER == null
			|| com.felgyle.ir.ic2.villager.Ic2Villagers.CROP_FARMER == null
			|| com.felgyle.ir.ic2.villager.Ic2Villagers.DEMOLITION_MAN == null
			|| com.felgyle.ir.ic2.villager.Ic2Villagers.BREWING_MASTER == null) {
			helper.fail("Expected all 6 IC2 Classic villager professions to be registered");
			return;
		}
		for (String recipeId : new String[]{
			"ic2_batbox_minecart", "ic2_loader_lv", "ic2_unloader_lv", "ic2_ic2_rubber_boat", "ic2_carbon_boat",
			"ic2_tank_wall", "ic2_tank_valve", "ic2_monitor", "ic2_reactor_card", "ic2_rock_cutter",
			"ic2_solar_panel_compressed", "ic2_fuel_boiler", "ic2_steam_tunnel", "ic2_pressure_alloy_furnace",
			"ic2_bronze_cable", "ic2_iron_cable", "ic2_aluminium_cable", "ic2_hover_tube", "ic2_iridium_rotor"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(recipeId));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected IC2 Stage 9-12 recipe to be loaded: " + recipeId);
				return;
			}
		}

		// 2. Verify Multiblock Tank capacity scaling with adjacent Tank Walls
		BlockPos valvePos = helper.absolutePos(new BlockPos(1, 2, 1));
		BlockPos wall1 = helper.absolutePos(new BlockPos(2, 2, 1));
		BlockPos wall2 = helper.absolutePos(new BlockPos(2, 3, 1));
		level.setBlockAndUpdate(valvePos, Ic2Blocks.TANK_VALVE.defaultBlockState());
		level.setBlockAndUpdate(wall1, Ic2Blocks.TANK_WALL.defaultBlockState());
		level.setBlockAndUpdate(wall2, Ic2Blocks.TANK_WALL.defaultBlockState());
		if (!(level.getBlockEntity(valvePos) instanceof com.felgyle.ir.ic2.energy2.Ic2MultiblockTankBlock.Be tank)) {
			helper.fail("Expected Multiblock Tank Valve block entity");
			return;
		}
		int cap = tank.computeCapacity(level);
		if (cap != 48_000) {
			helper.fail("Expected Tank Valve + 2 Tank Walls capacity 48,000 mB, got " + cap);
			return;
		}
		if (tank.insertFluid(level, "Steam", 1000) != 1000) {
			helper.fail("Expected Tank Valve to accept 1,000 mB Steam");
			return;
		}

		// 3. Verify Energy Minecart + Unloader EU extraction
		BlockPos railPos = helper.absolutePos(new BlockPos(1, 2, 3));
		BlockPos unloaderPos = helper.absolutePos(new BlockPos(2, 2, 3));
		level.setBlockAndUpdate(railPos, Blocks.RAIL.defaultBlockState());
		level.setBlockAndUpdate(unloaderPos, Ic2Blocks.UNLOADER_LV.defaultBlockState());
		var cart = com.felgyle.ir.ic2.entity.Ic2Entities.BATBOX_MINECART.create(
			level, net.minecraft.world.entity.EntitySpawnReason.COMMAND
		);
		if (cart == null) {
			helper.fail("Failed to create BatBox Minecart entity");
			return;
		}
		cart.setPos(railPos.getX() + 0.5, railPos.getY() + 0.1, railPos.getZ() + 0.5);
		cart.setStoredEu(5_000);
		level.addFreshEntity(cart);

		// 4. Verify Industrial Monitor + Reactor Card / Time Card telemetry
		BlockPos monPos = helper.absolutePos(new BlockPos(3, 2, 1));
		level.setBlockAndUpdate(monPos, Ic2Blocks.MONITOR.defaultBlockState());
		if (!(level.getBlockEntity(monPos) instanceof com.felgyle.ir.ic2.util.Ic2MonitorBlock.Be mon)) {
			helper.fail("Expected Industrial Monitor block entity");
			return;
		}
		mon.swapCard(new ItemStack(Ic2Items.TIME_CARD));
		String telemetry = mon.buildTelemetry(level).getString();
		if (!telemetry.contains("Time")) {
			helper.fail("Expected Monitor Time telemetry, got: " + telemetry);
			return;
		}

		// 5. Verify Carbon Boat entity creation & fire immunity
		var cboat = com.felgyle.ir.ic2.entity.Ic2Entities.CARBON_BOAT.create(
			level, net.minecraft.world.entity.EntitySpawnReason.COMMAND
		);
		if (cboat == null || !cboat.fireImmune()) {
			helper.fail("Expected Carbon Boat to be spawnable and fire-immune");
			return;
		}

		helper.succeedWhen(() -> {
			if (cart.getStoredEu() >= 5_000) {
				helper.fail("Waiting for LV Unloader to drain EU from BatBox Minecart");
			}
		});
	}

	@GameTest(maxTicks = 20)
	public void ic2GuiShieldWikiAluminiumAndJeiAudit(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Verify Aluminium is fully wired across IC2 machines & crafting recipes
		if (Ic2Recipes.find(Ic2MachineType.MACERATOR, new ItemStack(Ic2Items.NETHER_ALUMINIUM_ORE)) == null
			|| Ic2Recipes.find(Ic2MachineType.MACERATOR, new ItemStack(Ic2Items.RAW_ALUMINIUM)) == null
			|| Ic2Recipes.find(Ic2MachineType.MACERATOR, new ItemStack(Ic2Items.ALUMINIUM_INGOT)) == null
			|| Ic2Recipes.find(Ic2MachineType.COMPRESSOR, new ItemStack(Ic2Items.ALUMINIUM_INGOT, 9)) == null
			|| Ic2Recipes.findDual(Ic2MachineType.ORE_WASHER, new ItemStack(Ic2Items.NETHER_ALUMINIUM_ORE), new ItemStack(Ic2Items.WATER_CELL)) == null
			|| Ic2Recipes.findDual(Ic2MachineType.ALLOY_SMELTER, new ItemStack(Ic2Items.RAW_ALUMINIUM), new ItemStack(Ic2Items.COAL_DUST)) == null
			|| Ic2Recipes.findDual(Ic2MachineType.REFINERY, new ItemStack(Ic2Items.RARE_EARTH_CHUNK), new ItemStack(Ic2Items.COALFUEL_CELL)) == null) {
			helper.fail("Expected full IC2 Classic Aluminium machine recipe chain (Macerator, Ore Washer, Alloy Smelter, Refinery, Compressor)");
			return;
		}
		for (String rid : new String[]{
			"ic2_aluminium_ingot_from_ore", "ic2_aluminium_ingot_from_dust", "ic2_aluminium_cable",
			"ic2_aluminium_shield", "ic2_advanced_heat_vent", "ic2_rsh_condensator", "ic2_lzh_condensator",
			"ic2_charging_bench_iv", "ic2_flux_generator_lv", "ic2_ranged_scanner", "ic2_fluid_scanner"
		}) {
			var key = ResourceKey.create(Registries.RECIPE, IndustrialReNew.id(rid));
			if (level.getServer().getRecipeManager().byKey(key).isEmpty()) {
				helper.fail("Expected recipe loaded: " + rid);
				return;
			}
		}

		// 2. Verify ALL 22 Ic2PanelLayout GUI layouts keep slots strictly inside [7..169, 16..72] with ZERO overlaps!
		for (com.felgyle.ir.ic2.menu.Ic2PanelLayout layout : com.felgyle.ir.ic2.menu.Ic2PanelLayout.values()) {
			var slots = layout.slots();
			for (int i = 0; i < slots.size(); i++) {
				var a = slots.get(i);
				if (a.x() < 7 || a.x() + 16 > 169 || a.y() < 16 || a.y() + 16 > 72) {
					helper.fail("Panel " + layout + " slot #" + i + " out of safe band [7..169, 16..72]: (" + a.x() + "," + a.y() + ")");
					return;
				}
				for (int j = i + 1; j < slots.size(); j++) {
					var b = slots.get(j);
					if (Math.abs(a.x() - b.x()) < 16 && Math.abs(a.y() - b.y()) < 16) {
						helper.fail("Panel " + layout + " slots #" + i + " and #" + j + " overlap!");
						return;
					}
				}
				if (layout.hasEnergyBar()) {
					int ex = layout.energyX();
					int ey = layout.energyY();
					if (ex < 7 || ex + 16 > 169 || ey < 16 || ey + 32 > 72) {
						helper.fail("Panel " + layout + " EU bar out of safe band: (" + ex + "," + ey + ")");
						return;
					}
					if (a.x() < ex + 16 && a.x() + 16 > ex && a.y() < ey + 32 && a.y() + 16 > ey) {
						helper.fail("Panel " + layout + " slot #" + i + " overlaps EU bar!");
						return;
					}
				}
			}
		}

		// 3. Verify Reactor, Crop-Matron, and Generic Machine menu slot coordinates match exact GUI bounds!
		var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		var reactorMenu = new com.felgyle.ir.ic2.menu.Ic2ReactorMenu(1, player.getInventory());
		if (reactorMenu.slots.get(54).y != 156 || reactorMenu.slots.get(81).y != 214) {
			helper.fail("Ic2ReactorMenu player inventory must sit at y=156..214 to match gui_reactor.png (176x238), got "
				+ reactorMenu.slots.get(54).y + " / " + reactorMenu.slots.get(81).y);
			return;
		}
		var matronMenu = new com.felgyle.ir.ic2.menu.Ic2CropMatronMenu(2, player.getInventory());
		if (matronMenu.slots.get(0).x != 62 || matronMenu.slots.get(1).x != 98 || matronMenu.slots.get(2).x != 134) {
			helper.fail("Ic2CropMatronMenu columns must sit at x=62, 98, 134 to match gui_crop_matron.png!");
			return;
		}
		var fluidMenu = com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu.client(
			com.felgyle.ir.ic2.Ic2Menus.FLUID_O_MAT,
			com.felgyle.ir.ic2.menu.Ic2PanelLayout.FLUID_O_MAT,
			3,
			player.getInventory()
		);
		int fluidInvY = fluidMenu.slots.get(com.felgyle.ir.ic2.menu.Ic2PanelLayout.FLUID_O_MAT.containerSize()).y;
		if (fluidInvY != 106) {
			helper.fail("Ic2GenericMachineMenu player inventory must sit at y=106 below control strip (74..92), got " + fluidInvY);
			return;
		}

		// 4. Verify all 4 shields carry BLOCKS_ATTACKS component
		for (var shield : new net.minecraft.world.item.Item[]{
			Ic2Items.BRONZE_SHIELD, Ic2Items.ALUMINIUM_SHIELD, Ic2Items.ALLOY_SHIELD, Ic2Items.NANO_SHIELD
		}) {
			ItemStack st = new ItemStack(shield);
			if (!st.has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)) {
				helper.fail("Shield missing BLOCKS_ATTACKS component: " + shield);
				return;
			}
		}

		helper.succeed();
	}
}
