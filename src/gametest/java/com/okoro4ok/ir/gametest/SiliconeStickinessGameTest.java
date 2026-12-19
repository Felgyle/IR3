package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Automated Fabric GameTests verifying silicone_block piston stickiness rules.
 */
public final class SiliconeStickinessGameTest {
	@GameTest(maxTicks = 30)
	public void siliconePullsAndPushesAdjacentBlocks(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		BlockPos piston = new BlockPos(1, 1, 2);
		helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 2, 2, Blocks.STONE);
		helper.setBlock(2, 1, 3, Blocks.STONE);
		helper.setBlock(3, 1, 2, Blocks.STONE);

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 3, 2, 2);
				helper.assertBlockPresent(Blocks.STONE, 3, 1, 3);
				helper.assertBlockPresent(Blocks.STONE, 4, 1, 2);
				helper.setBlock(power, Blocks.AIR);
			})
			.thenExecuteAfter(6, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 2, 2, 2);
				helper.assertBlockPresent(Blocks.STONE, 2, 1, 3);
				helper.assertBlockPresent(Blocks.STONE, 3, 1, 2);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 30)
	public void siliconeChainsWithSilicone(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		BlockPos piston = new BlockPos(1, 1, 2);
		helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 1, 3, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 2, 3, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 2, 4, Blocks.OAK_PLANKS);

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 3);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 2, 3);
				helper.assertBlockPresent(Blocks.OAK_PLANKS, 3, 2, 4);
				helper.setBlock(power, Blocks.AIR);
			})
			.thenExecuteAfter(6, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 3);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 2, 3);
				helper.assertBlockPresent(Blocks.OAK_PLANKS, 2, 2, 4);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 30)
	public void siliconeDoesNotStickToSlimeOrHoney(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		BlockPos piston = new BlockPos(1, 1, 2);
		helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 2, 2, Blocks.STONE);
		helper.setBlock(2, 1, 1, Blocks.SLIME_BLOCK);
		helper.setBlock(2, 1, 3, Blocks.HONEY_BLOCK);

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 3, 2, 2);
				helper.assertBlockPresent(Blocks.SLIME_BLOCK, 2, 1, 1);
				helper.assertBlockPresent(Blocks.HONEY_BLOCK, 2, 1, 3);
				helper.setBlock(power, Blocks.AIR);
			})
			.thenExecuteAfter(6, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 2, 2, 2);
				helper.assertBlockPresent(Blocks.SLIME_BLOCK, 2, 1, 1);
				helper.assertBlockPresent(Blocks.HONEY_BLOCK, 2, 1, 3);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 30)
	public void slimeAndHoneyDoNotStickToSilicone(final GameTestHelper helper) {
		BlockPos powerSlime = new BlockPos(0, 1, 1);
		BlockPos pistonSlime = new BlockPos(1, 1, 1);
		helper.setBlock(pistonSlime, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 1, Blocks.SLIME_BLOCK);
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);

		BlockPos powerHoney = new BlockPos(0, 1, 5);
		BlockPos pistonHoney = new BlockPos(1, 1, 5);
		helper.setBlock(pistonHoney, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 5, Blocks.HONEY_BLOCK);
		helper.setBlock(2, 1, 4, ModBlocks.SILICONE_BLOCK);

		helper.setBlock(powerSlime, Blocks.REDSTONE_BLOCK);
		helper.setBlock(powerHoney, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(Blocks.SLIME_BLOCK, 3, 1, 1);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.HONEY_BLOCK, 3, 1, 5);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 4);
				helper.setBlock(powerSlime, Blocks.AIR);
				helper.setBlock(powerHoney, Blocks.AIR);
			})
			.thenExecuteAfter(6, () -> {
				helper.assertBlockPresent(Blocks.SLIME_BLOCK, 2, 1, 1);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.HONEY_BLOCK, 2, 1, 5);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 4);
			})
			.thenSucceed();
	}

	@GameTest(structure = "ir-gametest:wide_18x6x6", maxTicks = 25)
	public void siliconePushesTwelveBlockLimit(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		helper.setBlock(1, 1, 2, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		for (int x = 3; x <= 13; x++) {
			helper.setBlock(x, 1, 2, Blocks.STONE);
		}

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 14, 1, 2);
			})
			.thenSucceed();
	}

	@GameTest(structure = "ir-gametest:wide_18x6x6", maxTicks = 25)
	public void siliconeBlocksThirteenthBlock(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		helper.setBlock(1, 1, 2, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		for (int x = 3; x <= 14; x++) {
			helper.setBlock(x, 1, 2, Blocks.STONE);
		}

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 14, 1, 2);
				helper.assertBlockPresent(Blocks.AIR, 15, 1, 2);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 25)
	public void siliconeRespectsImmovableObsidian(final GameTestHelper helper) {
		BlockPos powerSide = new BlockPos(0, 1, 1);
		helper.setBlock(1, 1, 1, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 1, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 1, 2, Blocks.OBSIDIAN);

		BlockPos powerBlocked = new BlockPos(0, 1, 5);
		helper.setBlock(1, 1, 5, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 5, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(3, 1, 5, Blocks.OBSIDIAN);

		helper.setBlock(powerSide, Blocks.REDSTONE_BLOCK);
		helper.setBlock(powerBlocked, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 1);
				helper.assertBlockPresent(Blocks.OBSIDIAN, 2, 1, 2);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 5);
				helper.assertBlockPresent(Blocks.OBSIDIAN, 3, 1, 5);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 30)
	public void normalPistonPushesSiliconeAndAttachedBlock(final GameTestHelper helper) {
		BlockPos power = new BlockPos(0, 1, 2);
		helper.setBlock(1, 1, 2, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(2, 2, 2, Blocks.STONE);

		helper.setBlock(power, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 3, 2, 2);
				helper.setBlock(power, Blocks.AIR);
			})
			.thenExecuteAfter(6, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 2);
				helper.assertBlockPresent(Blocks.STONE, 3, 2, 2);
			})
			.thenSucceed();
	}

	@GameTest(structure = "ir-gametest:wide_18x6x6", maxTicks = 25)
	public void siliconeSticksToContinuousGroundLikeSlime(final GameTestHelper helper) {
		for (int x = 1; x <= 14; x++) {
			helper.setBlock(x, 0, 2, Blocks.STONE);
			helper.setBlock(x, 0, 4, Blocks.STONE);
		}

		BlockPos powerSilicone = new BlockPos(0, 1, 2);
		helper.setBlock(1, 1, 2, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 2, ModBlocks.SILICONE_BLOCK);

		BlockPos powerSlime = new BlockPos(0, 1, 4);
		helper.setBlock(1, 1, 4, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 1, 4, Blocks.SLIME_BLOCK);

		helper.setBlock(powerSilicone, Blocks.REDSTONE_BLOCK);
		helper.setBlock(powerSlime, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 2, 1, 2);
				helper.assertBlockPresent(Blocks.SLIME_BLOCK, 2, 1, 4);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 10)
	public void siliconeHasHoneySoundAndSlowingProperties(final GameTestHelper helper) {
		BlockState state = ModBlocks.SILICONE_BLOCK.defaultBlockState();
		if (state.getBlock().getSpeedFactor() != 0.4F) {
			helper.fail("Expected silicone_block speedFactor 0.4F, got " + state.getBlock().getSpeedFactor());
		}
		if (state.getBlock().getJumpFactor() != 0.5F) {
			helper.fail("Expected silicone_block jumpFactor 0.5F, got " + state.getBlock().getJumpFactor());
		}
		if (state.getSoundType() != SoundType.HONEY_BLOCK) {
			helper.fail("Expected silicone_block SoundType.HONEY_BLOCK, got " + state.getSoundType());
		}
		if (state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 0.0F) {
			helper.fail("Expected silicone_block instant break destroySpeed 0.0F, got " + state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO));
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void siliconeUnpacksIntoNineSilicone(final GameTestHelper helper) {
		var input = CraftingInput.of(1, 1, List.of(new ItemStack(ModItems.SILICONE_BLOCK)));
		var recipe = helper.getLevel().recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.orElseThrow(() -> new AssertionError("Missing reverse recipe for ir:silicone_block"));
		ItemStack result = recipe.value().assemble(input);
		if (!result.is(ModItems.SILICONE) || result.getCount() != 9) {
			helper.fail("Expected 9 ir:silicone, got " + result.getCount() + "x " + result.getItem());
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 25)
	public void siliconeMovesAllHorizontalDirectionsWhenAboveGround(final GameTestHelper helper) {
		// North: piston at (3, 1, 5) facing NORTH -> silicone moves from (3, 1, 4) to (3, 1, 3)
		helper.setBlock(3, 1, 5, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.NORTH));
		helper.setBlock(3, 1, 4, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(3, 1, 6, Blocks.REDSTONE_BLOCK);

		// South: piston at (1, 1, 1) facing SOUTH -> silicone moves from (1, 1, 2) to (1, 1, 3)
		helper.setBlock(1, 1, 1, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.SOUTH));
		helper.setBlock(1, 1, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(1, 1, 0, Blocks.REDSTONE_BLOCK);

		// East: piston at (1, 3, 2) facing EAST -> silicone moves from (2, 3, 2) to (3, 3, 2)
		helper.setBlock(1, 3, 2, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(2, 3, 2, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(0, 3, 2, Blocks.REDSTONE_BLOCK);

		// West: piston at (6, 3, 5) facing WEST -> silicone moves from (5, 3, 5) to (4, 3, 5)
		helper.setBlock(6, 3, 5, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.WEST));
		helper.setBlock(5, 3, 5, ModBlocks.SILICONE_BLOCK);
		helper.setBlock(7, 3, 5, Blocks.REDSTONE_BLOCK);

		helper.startSequence()
			.thenExecuteAfter(5, () -> {
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 1, 3);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 1, 1, 3);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 3, 3, 2);
				helper.assertBlockPresent(ModBlocks.SILICONE_BLOCK, 4, 3, 5);
			})
			.thenSucceed();
	}
}
