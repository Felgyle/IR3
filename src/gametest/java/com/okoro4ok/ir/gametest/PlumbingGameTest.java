package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.world.level.block.PipeBlock;
import com.okoro4ok.ir.world.level.block.SpigotBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * Automated Fabric GameTests verifying 6-way pipe connectivity with adjacent pipes and oriented spigots.
 */
public final class PlumbingGameTest {
	@GameTest(maxTicks = 15)
	public void pipesConnectToAdjacentPipesAndOrientedSpigots(final GameTestHelper helper) {
		BlockPos center = new BlockPos(2, 2, 2);
		helper.setBlock(center, ModBlocks.COPPER_PIPE);
		helper.setBlock(center.east(), ModBlocks.BRASS_PIPE);
		// Floor spigot sitting on top of center pipe -> attaches DOWN into center pipe
		helper.setBlock(
			center.above(),
			ModBlocks.COPPER_SPIGOT.defaultBlockState()
				.setValue(SpigotBlock.FACE, AttachFace.FLOOR)
				.setValue(SpigotBlock.FACING, Direction.NORTH)
		);
		// Ceiling spigot hanging under center pipe -> attaches UP into center pipe
		helper.setBlock(
			center.below(),
			ModBlocks.BRASS_SPIGOT.defaultBlockState()
				.setValue(SpigotBlock.FACE, AttachFace.CEILING)
				.setValue(SpigotBlock.FACING, Direction.SOUTH)
		);
		// Wall spigot on west side pointing WEST -> attaches EAST into center pipe
		helper.setBlock(
			center.west(),
			ModBlocks.COPPER_SPIGOT.defaultBlockState()
				.setValue(SpigotBlock.FACE, AttachFace.WALL)
				.setValue(SpigotBlock.FACING, Direction.WEST)
		);
		// Wall spigot on north side pointing EAST -> attaches WEST (NOT into center pipe!)
		helper.setBlock(
			center.north(),
			ModBlocks.COPPER_SPIGOT.defaultBlockState()
				.setValue(SpigotBlock.FACE, AttachFace.WALL)
				.setValue(SpigotBlock.FACING, Direction.EAST)
		);

		helper.startSequence()
			.thenExecuteAfter(2, () -> {
				BlockState centerState = helper.getBlockState(center);
				if (!centerState.getValue(PipeBlock.EAST)) {
					helper.fail("Expected copper_pipe to connect EAST to adjacent brass_pipe");
				}
				if (!centerState.getValue(PipeBlock.UP)) {
					helper.fail("Expected copper_pipe to connect UP to FLOOR spigot");
				}
				if (!centerState.getValue(PipeBlock.DOWN)) {
					helper.fail("Expected copper_pipe to connect DOWN to CEILING spigot");
				}
				if (!centerState.getValue(PipeBlock.WEST)) {
					helper.fail("Expected copper_pipe to connect WEST to WALL spigot facing WEST");
				}
				if (centerState.getValue(PipeBlock.NORTH)) {
					helper.fail("Expected copper_pipe NOT to connect NORTH to perpendicular WALL spigot");
				}
				BlockState eastState = helper.getBlockState(center.east());
				if (!eastState.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.WEST))) {
					helper.fail("Expected brass_pipe to connect WEST back to copper_pipe");
				}
			})
			.thenSucceed();
	}
}
