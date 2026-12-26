package com.felgyle.ir.gametest;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.block.Ic2GeneratorBlockEntity;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.block.Ic2StorageBlock;
import com.felgyle.ir.ic2.block.Ic2StorageBlockEntity;
import com.felgyle.ir.ic2.block.Ic2TransformerBlock;
import com.felgyle.ir.ic2.energy.EuItemHelper;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
}
