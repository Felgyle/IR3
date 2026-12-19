package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.world.entity.AbstractClimbingCritterEntity;
import com.okoro4ok.ir.world.entity.GeckoEntity;
import com.okoro4ok.ir.world.entity.ToucanEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

/**
 * Automated Fabric GameTests verifying Leopard Gecko and Toucan entities and spawn eggs.
 */
public final class CrittersGameTest {
	@GameTest(maxTicks = 20)
	public void crittersSpawnBreedAndEggsResolveEntities(final GameTestHelper helper) {
		ItemStack geckoEgg = new ItemStack(ModItems.GECKO_SPAWN_EGG);
		ItemStack toucanEgg = new ItemStack(ModItems.TOUCAN_SPAWN_EGG);

		if (SpawnEggItem.getType(geckoEgg) != ModEntities.GECKO) {
			helper.fail("gecko_spawn_egg did not resolve to ModEntities.GECKO");
		}
		if (SpawnEggItem.getType(toucanEgg) != ModEntities.TOUCAN) {
			helper.fail("toucan_spawn_egg did not resolve to ModEntities.TOUCAN");
		}

		BlockPos pos = new BlockPos(2, 2, 2);
		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, pos.east());
		ToucanEntity toucan = helper.spawn(ModEntities.TOUCAN, pos.south());

		if (!gecko.isFood(new ItemStack(Items.SPIDER_EYE))) {
			helper.fail("Expected gecko to accept spider_eye as food");
		}
		if (!toucan.isFood(new ItemStack(Items.MELON_SLICE))) {
			helper.fail("Expected toucan to accept melon_slice as food");
		}

		ServerLevel level = helper.getLevel();
		AgeableMob babyGecko = gecko.getBreedOffspring(level, gecko);
		AgeableMob babyToucan = toucan.getBreedOffspring(level, toucan);
		if (babyGecko == null || babyToucan == null) {
			helper.fail("Expected both critters to produce valid breed offspring");
		}

		if (!(gecko.getNavigation() instanceof GroundPathNavigation)) {
			helper.fail("Expected gecko to use GroundPathNavigation (without stale WallClimberNavigation spinning)");
		}

		helper.assertEntityPresent(ModEntities.GECKO, pos.east());
		helper.assertEntityPresent(ModEntities.TOUCAN, pos.south());
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void climbingCrittersDetectAndAscendVerticalWall(final GameTestHelper helper) {
		// Build a 3-block-tall wooden log trunk on the north side of the spawn column
		for (int x = 1; x <= 3; x++) {
			for (int y = 2; y <= 4; y++) {
				helper.setBlock(new BlockPos(x, y, 1), Blocks.OAK_LOG);
			}
		}

		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 2));
		gecko.setYRot(180.0F);
		gecko.setDeltaMovement(0.0D, 0.0D, -0.35D);
		gecko.getMoveControl().setWantedPosition(
			helper.absolutePos(new BlockPos(2, 4, 1)).getX() + 0.5D,
			helper.absolutePos(new BlockPos(2, 4, 1)).getY(),
			helper.absolutePos(new BlockPos(2, 4, 1)).getZ() + 0.5D,
			1.2D
		);

		helper.succeedWhen(() -> {
			if (!gecko.isClimbing() || gecko.getClimbFace() != Direction.NORTH || !gecko.onClimbable()) {
				helper.fail("Expected gecko to cling to NORTH wooden log trunk (climbing=" + gecko.isClimbing() + ", face=" + gecko.getClimbFace() + ")");
			}
		});
	}

	@GameTest(maxTicks = 40)
	public void climbingCrittersCanClimbLeavesAndSolidBlocks(final GameTestHelper helper) {
		for (int x = 1; x <= 3; x++) {
			for (int y = 2; y <= 4; y++) {
				helper.setBlock(new BlockPos(x, y, 1), Blocks.OAK_LEAVES);
			}
		}

		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 2));
		gecko.setYRot(180.0F);
		gecko.setDeltaMovement(0.0D, 0.0D, -0.35D);
		gecko.getMoveControl().setWantedPosition(
			helper.absolutePos(new BlockPos(2, 4, 1)).getX() + 0.5D,
			helper.absolutePos(new BlockPos(2, 4, 1)).getY(),
			helper.absolutePos(new BlockPos(2, 4, 1)).getZ() + 0.5D,
			1.2D
		);

		helper.succeedWhen(() -> {
			if (!gecko.isClimbing() || gecko.getClimbFace() != Direction.NORTH || !gecko.onClimbable()) {
				helper.fail("Expected gecko to climb NORTH oak leaves wall (climbing=" + gecko.isClimbing() + ", face=" + gecko.getClimbFace() + ")");
			}
		});
	}

	@GameTest(maxTicks = 120)
	public void climbingCrittersActivelySeekAndClimbNearbyTree(final GameTestHelper helper) {
		// Ensure a solid floor across the test enclosure and build a 5-block oak tree with leaves on top
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		for (int y = 2; y <= 6; y++) {
			helper.setBlock(new BlockPos(2, y, 1), Blocks.OAK_LOG);
		}
		for (int x = 1; x <= 3; x++) {
			for (int z = 0; z <= 2; z++) {
				if (x != 2 || z != 1) {
					helper.setBlock(new BlockPos(x, 6, z), Blocks.OAK_LEAVES);
				}
			}
		}

		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 3));
		double startY = gecko.getY();

		helper.succeedWhen(() -> {
			if (!gecko.isClimbing() || gecko.getY() < startY + 1.0D) {
				helper.fail("Expected gecko to walk to nearby oak tree and climb its wooden trunk (climbing="
					+ gecko.isClimbing() + ", dy=" + (gecko.getY() - startY) + ")");
			}
		});
	}

	@GameTest(maxTicks = 100)
	public void geckoPounceHuntsSmallSlime(final GameTestHelper helper) {
		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 2));
		Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(2, 2, 4));
		slime.setSize(1, true);
		slime.setNoAi(true);

		helper.succeedWhen(() -> {
			if (slime.isAlive()) {
				helper.fail("Expected gecko to stalk, crouch, and pounce-eat tiny slime (phase=" + gecko.getHuntPhase() + ")");
			}
		});
	}
}
