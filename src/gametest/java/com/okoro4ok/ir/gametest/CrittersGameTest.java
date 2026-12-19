package com.okoro4ok.ir.gametest;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.registry.ModEntities;
import com.okoro4ok.ir.registry.ModItems;
import com.okoro4ok.ir.world.entity.GeckoEntity;
import com.okoro4ok.ir.world.entity.JumpingSpiderEntity;
import com.okoro4ok.ir.world.entity.OtterEntity;
import com.okoro4ok.ir.world.entity.RolyPolyEntity;
import com.okoro4ok.ir.world.entity.ToucanEntity;
import com.okoro4ok.ir.world.level.block.HollowLogBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Automated Fabric GameTests verifying critters, breeding foods, climbing without levitation/spinning,
 * hollow log living next to trenches, and hunting.
 */
public final class CrittersGameTest {
	@GameTest(maxTicks = 20)
	public void crittersSpawnBreedAndEggsResolveEntities(final GameTestHelper helper) {
		if (SpawnEggItem.getType(new ItemStack(ModItems.GECKO_SPAWN_EGG)) != ModEntities.GECKO) {
			helper.fail("gecko_spawn_egg did not resolve to ModEntities.GECKO");
		}
		if (SpawnEggItem.getType(new ItemStack(ModItems.TOUCAN_SPAWN_EGG)) != ModEntities.TOUCAN) {
			helper.fail("toucan_spawn_egg did not resolve to ModEntities.TOUCAN");
		}

		BlockPos pos = new BlockPos(2, 2, 2);
		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, pos.east());
		ToucanEntity toucan = helper.spawn(ModEntities.TOUCAN, pos.south());
		OtterEntity otter = helper.spawn(ModEntities.OTTER, pos.west());
		JumpingSpiderEntity spider = helper.spawn(ModEntities.JUMPING_SPIDER, pos.north());
		RolyPolyEntity roly = helper.spawn(ModEntities.ROLY_POLY, pos);

		if (!gecko.isFood(new ItemStack(Items.SLIME_BALL))) {
			helper.fail("Expected gecko to accept slime_ball as food");
		}
		if (!toucan.isFood(new ItemStack(Items.APPLE))) {
			helper.fail("Expected toucan to accept apple as food");
		}
		if (!spider.isFood(new ItemStack(Items.ROTTEN_FLESH))) {
			helper.fail("Expected jumping spider to accept rotten_flesh as food");
		}
		if (!roly.isFood(new ItemStack(Items.HANGING_ROOTS))) {
			helper.fail("Expected roly-poly to accept hanging_roots as food");
		}
		if (!otter.isFood(new ItemStack(Items.COD)) || otter.isFood(new ItemStack(Items.PUFFERFISH))) {
			helper.fail("Expected otter to accept cod and reject pufferfish");
		}

		ServerLevel level = helper.getLevel();
		AgeableMob babyGecko = gecko.getBreedOffspring(level, gecko);
		AgeableMob babyToucan = toucan.getBreedOffspring(level, toucan);
		if (babyGecko == null || babyToucan == null) {
			helper.fail("Expected critters to produce valid breed offspring");
		}
		if (!(gecko.getNavigation() instanceof GroundPathNavigation)) {
			helper.fail("Expected gecko to use GroundPathNavigation");
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 180)
	public void climbingCrittersActivelySeekAndClimbNearbyTree(final GameTestHelper helper) {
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
		gecko.setHomeTreePos(helper.absolutePos(new BlockPos(2, 2, 1)));
		double startY = gecko.getY();

		helper.succeedWhen(() -> {
			if (!gecko.isClimbing() || gecko.getY() < startY + 0.8D) {
				helper.fail("Expected gecko to walk to nearby oak tree and climb its wooden trunk (climbing="
					+ gecko.isClimbing() + ", dy=" + (gecko.getY() - startY) + ", pos=" + gecko.position() + ")");
			}
		});
	}

	@GameTest(maxTicks = 220)
	public void geckoEntersHollowLogNextToTrenchWithoutSpinningOrLevitating(final GameTestHelper helper) {
		// Replicate user's exact test arena: flat grass + horizontal hollow log + 2-deep trench beside it!
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
				helper.setBlock(new BlockPos(x, 2, z), Blocks.GRASS_BLOCK);
			}
		}
		// Dig a 2-block-deep trench on x == 3 right next to the hollow log at (2, 3, 2)
		for (int z = 0; z <= 4; z++) {
			helper.setBlock(new BlockPos(3, 2, z), Blocks.AIR);
			helper.setBlock(new BlockPos(3, 1, z), Blocks.AIR);
			helper.setBlock(new BlockPos(3, 0, z), Blocks.DIRT);
		}
		helper.setBlock(
			new BlockPos(2, 3, 2),
			ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z)
		);

		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 3, 4));
		gecko.setHomeHollowLogPos(helper.absolutePos(new BlockPos(2, 3, 2)));

		final boolean[] enteredLog = { false };
		final float[] lastYaw = { gecko.getYRot() };
		final float[] windowYaw = { 0.0F };
		final Vec3[] windowPos = { gecko.position() };
		final int[] windowTicks = { 0 };
		final int[] totalTicks = { 0 };

		helper.onEachTick(() -> {
			totalTicks[0]++;
			if (gecko.isInsideHollowLog()) {
				enteredLog[0] = true;
			}
			// Verify ZERO mid-air levitation: never noGravity while outside a log without climbing!
			if (gecko.isNoGravity() && !gecko.isClimbing()) {
				helper.fail("Gecko levitated with noGravity=true while not climbing at tick " + totalTicks[0] + " pos=" + gecko.position());
			}
			// Verify ZERO spinning in place
			float dYaw = Math.abs(Mth.wrapDegrees(gecko.getYRot() - lastYaw[0]));
			windowYaw[0] += dYaw;
			lastYaw[0] = gecko.getYRot();
			windowTicks[0]++;
			if (windowTicks[0] >= 20) {
				double moved = gecko.position().distanceTo(windowPos[0]);
				if (moved < 0.25D && windowYaw[0] > 320.0F) {
					helper.fail("Gecko spun in place! moved=" + moved + " accumYaw=" + windowYaw[0] + " tick=" + totalTicks[0] + " pos=" + gecko.position());
				}
				windowYaw[0] = 0.0F;
				windowPos[0] = gecko.position();
				windowTicks[0] = 0;
			}
		});

		helper.runAfterDelay(200, () -> {
			if (!enteredLog[0]) {
				helper.fail("Expected gecko to cleanly enter its hollow oak log within 200 ticks (pos=" + gecko.position() + ", inLog=" + gecko.isInsideHollowLog() + ")");
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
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

	@GameTest(maxTicks = 260)
	public void multiCritterComplexTerrainNoSpinNoLevitation(final GameTestHelper helper) {
		// Build a 5x5 terrain with: 1-block grass pit, 2-block connected hollow log, and 4-block oak tree with canopy
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
				helper.setBlock(new BlockPos(x, 2, z), Blocks.GRASS_BLOCK);
			}
		}
		// 1-block pit at (1, 2, 3) and (1, 2, 4)
		helper.setBlock(new BlockPos(1, 2, 3), Blocks.AIR);
		helper.setBlock(new BlockPos(1, 2, 4), Blocks.AIR);
		// 2-block connected horizontal hollow log at (3, 3, 2) and (3, 3, 3)
		helper.setBlock(new BlockPos(3, 3, 2), ModBlocks.HOLLOW_BIRCH_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z));
		helper.setBlock(new BlockPos(3, 3, 3), ModBlocks.HOLLOW_BIRCH_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z));
		// Oak tree trunk at (0, 3..6, 0) with leaves overhang
		for (int y = 3; y <= 6; y++) {
			helper.setBlock(new BlockPos(0, y, 0), Blocks.OAK_LOG);
		}
		helper.setBlock(new BlockPos(1, 6, 0), Blocks.OAK_LEAVES);
		helper.setBlock(new BlockPos(0, 6, 1), Blocks.OAK_LEAVES);
		helper.setBlock(new BlockPos(1, 6, 1), Blocks.OAK_LEAVES);

		GeckoEntity g1 = helper.spawn(ModEntities.GECKO, new BlockPos(1, 2, 3)); // inside 1-block pit!
		GeckoEntity g2 = helper.spawn(ModEntities.GECKO, new BlockPos(3, 3, 4)); // right at hollow log entrance!
		JumpingSpiderEntity s1 = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(2, 3, 1));
		RolyPolyEntity r1 = helper.spawn(ModEntities.ROLY_POLY, new BlockPos(4, 3, 1));
		com.okoro4ok.ir.world.entity.AbstractClimbingCritterEntity[] all = { g1, g2, s1, r1 };

		float[] lastYaw = new float[all.length];
		float[] accumYaw = new float[all.length];
		Vec3[] anchorPos = new Vec3[all.length];
		for (int i = 0; i < all.length; i++) {
			lastYaw[i] = all[i].getYRot();
			anchorPos[i] = all[i].position();
		}
		int[] windowTick = { 0 };
		int[] totalTick = { 0 };
		boolean[] climbedOutOfPit = { false };

		helper.onEachTick(() -> {
			totalTick[0]++;
			if (g1.getY() >= helper.absolutePos(new BlockPos(1, 3, 3)).getY() - 0.1D) {
				climbedOutOfPit[0] = true;
			}
			windowTick[0]++;
			for (int i = 0; i < all.length; i++) {
				var m = all[i];
				if (!m.isAlive()) {
					continue;
				}
				if (m.isNoGravity() && !m.isClimbing()) {
					helper.fail("Mob " + i + " levitated with noGravity=true while not climbing at tick " + totalTick[0]);
				}
				accumYaw[i] += Math.abs(Mth.wrapDegrees(m.getYRot() - lastYaw[i]));
				lastYaw[i] = m.getYRot();
				if (windowTick[0] >= 20) {
					double moved = m.position().distanceTo(anchorPos[i]);
					if (moved < 0.22D && accumYaw[i] > 280.0F) {
						helper.fail("Mob " + i + " (" + m.getClass().getSimpleName() + ") spun in place! moved=" + moved
							+ " accumYaw=" + accumYaw[i] + " tick=" + totalTick[0] + " pos=" + m.position()
							+ " climbing=" + m.isClimbing() + " inLog=" + m.isInsideHollowLog());
					}
					accumYaw[i] = 0.0F;
					anchorPos[i] = m.position();
				}
			}
			if (windowTick[0] >= 20) {
				windowTick[0] = 0;
			}
		});

		helper.runAfterDelay(240, () -> {
			if (!climbedOutOfPit[0]) {
				helper.fail("Expected gecko spawned in 1-block pit to jump/climb out cleanly (pos=" + g1.position() + ")");
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 220)
	public void geckoSpiderAndRolyPolyClimbAnySolidBlocksAndAllLeavesUpsideDown(final GameTestHelper helper) {
		// Floor
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		// Solid Soul Sandstone wall + Glass/Stone ceiling overhang (tests ANY solid block wall & ceiling for Gecko!)
		for (int y = 2; y <= 3; y++) {
			helper.setBlock(new BlockPos(1, y, 1), ModBlocks.SOUL_SANDSTONE);
		}
		for (int z = 1; z <= 3; z++) {
			helper.setBlock(new BlockPos(1, 4, z), Blocks.STONE);
		}

		// Rubber Leaves + Cherry Leaves wall & ceiling overhang (tests ALL leaf types for Spider & Roly-Poly!)
		helper.setBlock(new BlockPos(3, 2, 1), ModBlocks.RUBBER_LEAVES);
		helper.setBlock(new BlockPos(3, 3, 1), Blocks.CHERRY_LEAVES);
		for (int z = 1; z <= 3; z++) {
			helper.setBlock(new BlockPos(3, 4, z), ModBlocks.RUBBER_LEAVES);
		}

		GeckoEntity gecko = helper.spawn(ModEntities.GECKO, new BlockPos(1, 2, 2));
		gecko.setHomeTreePos(helper.absolutePos(new BlockPos(1, 2, 1)));
		JumpingSpiderEntity spider = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(3, 2, 2));
		RolyPolyEntity roly = helper.spawn(ModEntities.ROLY_POLY, new BlockPos(3, 2, 3));

		// Verify surface priority directly accepts arbitrary solid blocks (stone, glass, soul sandstone) and ALL leaves!
		BlockPos stonePos = helper.absolutePos(new BlockPos(1, 4, 2));
		BlockPos rubberLeafPos = helper.absolutePos(new BlockPos(3, 2, 1));
		BlockPos cherryLeafPos = helper.absolutePos(new BlockPos(3, 3, 1));
		if (!gecko.isClimbableSurface(stonePos) || !gecko.isClimbableSurface(rubberLeafPos) || !gecko.isClimbableSurface(cherryLeafPos)) {
			helper.fail("Gecko must be able to climb stone, rubber leaves, and cherry leaves");
		}
		if (!spider.isClimbableSurface(stonePos) || !spider.isClimbableSurface(rubberLeafPos) || !spider.isClimbableSurface(cherryLeafPos)) {
			helper.fail("JumpingSpider must be able to climb stone, rubber leaves, and cherry leaves");
		}
		if (!roly.isClimbableSurface(stonePos) || !roly.isClimbableSurface(rubberLeafPos) || !roly.isClimbableSurface(cherryLeafPos)) {
			helper.fail("RolyPoly must be able to climb stone, rubber leaves, and cherry leaves");
		}

		boolean[] geckoClimbedSolid = { false };
		boolean[] geckoUpsideDownSolid = { false };
		boolean[] spiderClimbedLeaves = { false };

		helper.onEachTick(() -> {
			if (gecko.isClimbing() && gecko.getY() > helper.absolutePos(new BlockPos(1, 2, 2)).getY() + 0.4D) {
				geckoClimbedSolid[0] = true;
			}
			if (gecko.isClimbingCeiling()) {
				geckoUpsideDownSolid[0] = true;
			}
			if (spider.isClimbing()) {
				spiderClimbedLeaves[0] = true;
			}
			if ((gecko.isNoGravity() && !gecko.isClimbing()) || (spider.isNoGravity() && !spider.isClimbing())) {
				helper.fail("Unexpected levitation during solid/leaves climbing test");
			}
		});

		helper.succeedWhen(() -> {
			if (!geckoClimbedSolid[0] || !geckoUpsideDownSolid[0] || !spiderClimbedLeaves[0]) {
				helper.fail("Expected gecko to climb solid Soul Sandstone + upside-down under Stone ceiling, and spider to climb Rubber/Cherry leaves"
					+ " (geckoWall=" + geckoClimbedSolid[0] + ", geckoCeil=" + geckoUpsideDownSolid[0] + ", spiderLeaves=" + spiderClimbedLeaves[0] + ")");
			}
		});
	}

	@GameTest(maxTicks = 160)
	public void adultsAndBabiesEscapeVerticalHollowLogRimCleanly(final GameTestHelper helper) {
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		// 3-block-tall vertical hollow log pillar at (2, 2..4, 2) — exact setup from user screenshot!
		for (int y = 2; y <= 4; y++) {
			helper.setBlock(new BlockPos(2, y, 2), ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Y));
		}

		// Spawn adult gecko inside bottom of vertical pillar, baby gecko on top 2px rim, baby spider & baby roly-poly inside!
		GeckoEntity adultGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 2));
		GeckoEntity babyGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 5, 2));
		babyGecko.setBaby(true);
		// Place baby directly on the 2px north rim of the vertical hollow log!
		BlockPos absTop = helper.absolutePos(new BlockPos(2, 5, 2));
		babyGecko.setPos(absTop.getX() + 0.5D, absTop.getY(), absTop.getZ() + 0.08D);

		JumpingSpiderEntity babySpider = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(2, 3, 2));
		babySpider.setBaby(true);
		RolyPolyEntity babyRoly = helper.spawn(ModEntities.ROLY_POLY, new BlockPos(2, 4, 2));
		babyRoly.setBaby(true);

		BlockPos absCol = helper.absolutePos(new BlockPos(2, 2, 2));
		com.okoro4ok.ir.world.entity.AbstractClimbingCritterEntity[] mobs = { adultGecko, babyGecko, babySpider, babyRoly };
		Vec3[] prevPos = { adultGecko.position(), babyGecko.position(), babySpider.position(), babyRoly.position() };

		// Assert ZERO jerky single-tick teleportation (> 0.55 blocks horizontal or > 0.65 total) while escaping over the rim!
		helper.onEachTick(() -> {
			for (int i = 0; i < mobs.length; i++) {
				Vec3 cur = mobs[i].position();
				Vec3 delta = cur.subtract(prevPos[i]);
				double horiz = Math.hypot(delta.x, delta.z);
				if (horiz > 0.50D || Math.abs(delta.y) > 0.65D) {
					helper.fail("Jerky jump on " + mobs[i].getClass().getSimpleName()
						+ " (baby=" + mobs[i].isBaby() + "): delta=" + delta
						+ " from=" + prevPos[i] + " to=" + cur
						+ " climbing=" + mobs[i].isClimbing() + " rimExit=" + mobs[i].isSmoothRimExitActive());
				}
				prevPos[i] = cur;
			}
		});

		helper.succeedWhen(() -> {
			for (var m : mobs) {
				boolean stillInOrOnPillar = m.blockPosition().getX() == absCol.getX()
					&& m.blockPosition().getZ() == absCol.getZ();
				if (stillInOrOnPillar) {
					helper.fail("Critter " + m.getClass().getSimpleName() + " (baby=" + m.isBaby()
						+ ") is still trapped in/on vertical hollow log pillar at " + m.position());
				}
			}
		});
	}

	@GameTest(maxTicks = 280)
	public void babiesAndAdultsExploreAllInnerFacesOfHorizontalHollowLog(final GameTestHelper helper) {
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		// 2-block horizontal hollow log along Z axis
		helper.setBlock(new BlockPos(2, 2, 1), ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z));
		helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z));

		GeckoEntity parentGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 3));
		parentGecko.setHomeHollowLogPos(helper.absolutePos(new BlockPos(2, 2, 2)));
		GeckoEntity babyGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 2, 3));
		babyGecko.setBaby(true);
		babyGecko.setHomeHollowLogPos(helper.absolutePos(new BlockPos(2, 2, 2)));

		JumpingSpiderEntity spider = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(2, 2, 0));
		spider.setHomeHollowLogPos(helper.absolutePos(new BlockPos(2, 2, 1)));

		boolean[] babyEntered = { false };
		boolean[] climbedInnerSideOrCeil = { false };

		helper.onEachTick(() -> {
			if (babyGecko.isInsideHollowLog()) {
				babyEntered[0] = true;
			}
			if ((babyGecko.isInsideHollowLog() && (babyGecko.getWallHeading() != 0 || babyGecko.isClimbingCeiling()))
				|| (spider.isInsideHollowLog() && (spider.getWallHeading() != 0 || spider.isClimbingCeiling()))) {
				climbedInnerSideOrCeil[0] = true;
			}
		});

		helper.succeedWhen(() -> {
			if (!babyEntered[0] || !climbedInnerSideOrCeil[0]) {
				helper.fail("Expected baby gecko to enter hollow log and critters to climb inner side walls/ceiling"
					+ " (babyEntered=" + babyEntered[0] + ", innerWallOrCeil=" + climbedInnerSideOrCeil[0] + ")");
			}
		});
	}

	@GameTest(maxTicks = 240)
	public void allSpeciesAdultsAndBabiesNeverGetStuckOnHollowLogRims(final GameTestHelper helper) {
		// Exact layout from user screenshot: 3-block vertical hollow log pillar + adjacent horizontal hollow log!
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		for (int y = 2; y <= 4; y++) {
			helper.setBlock(new BlockPos(2, y, 2), ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Y));
		}
		helper.setBlock(new BlockPos(2, 2, 1), ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Z));

		BlockPos absTop = helper.absolutePos(new BlockPos(2, 5, 2));
		GeckoEntity adultGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 5, 2));
		adultGecko.setPos(absTop.getX() + 0.5D, absTop.getY(), absTop.getZ() + 0.08D);
		GeckoEntity babyGecko = helper.spawn(ModEntities.GECKO, new BlockPos(2, 5, 2));
		babyGecko.setBaby(true);
		babyGecko.setPos(absTop.getX() + 0.5D, absTop.getY(), absTop.getZ() + 0.92D);

		JumpingSpiderEntity adultSpider = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(2, 5, 2));
		adultSpider.setPos(absTop.getX() + 0.08D, absTop.getY(), absTop.getZ() + 0.5D);
		JumpingSpiderEntity babySpider = helper.spawn(ModEntities.JUMPING_SPIDER, new BlockPos(2, 5, 2));
		babySpider.setBaby(true);
		babySpider.setPos(absTop.getX() + 0.92D, absTop.getY(), absTop.getZ() + 0.5D);

		RolyPolyEntity adultRoly = helper.spawn(ModEntities.ROLY_POLY, new BlockPos(2, 4, 2));
		RolyPolyEntity babyRoly = helper.spawn(ModEntities.ROLY_POLY, new BlockPos(2, 3, 2));
		babyRoly.setBaby(true);

		com.okoro4ok.ir.world.entity.AbstractClimbingCritterEntity[] all = {
			adultGecko, babyGecko, adultSpider, babySpider, adultRoly, babyRoly
		};
		int[] ticksOnRim = new int[all.length];

		helper.onEachTick(() -> {
			for (int i = 0; i < all.length; i++) {
				var m = all[i];
				if (!m.isAlive()) {
					continue;
				}
				boolean onRim = m.blockPosition().getX() == absTop.getX()
					&& m.blockPosition().getZ() == absTop.getZ()
					&& m.getY() >= absTop.getY() - 0.15D;
				if (onRim) {
					ticksOnRim[i]++;
					if (ticksOnRim[i] > 45) {
						helper.fail("Mob " + m.getClass().getSimpleName() + " (baby=" + m.isBaby()
							+ ") stayed stuck on the 2px vertical hollow log rim for >45 ticks at " + m.position());
					}
				} else {
					ticksOnRim[i] = 0;
				}
			}
		});

		helper.runAfterDelay(210, helper::succeed);
	}

	@GameTest(maxTicks = 240)
	public void singleBlockVerticalHollowLogClimbInAndBabyRimExitSmooth(final GameTestHelper helper) {
		for (int x = 0; x <= 6; x++) {
			for (int z = 0; z <= 6; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		// 1-block-tall vertical hollow log (exact layout from user gameplay video 2026-12-20 01-52-13.mp4)
		BlockPos relLog = new BlockPos(3, 2, 3);
		helper.setBlock(relLog, ModBlocks.HOLLOW_OAK_LOG.defaultBlockState().setValue(HollowLogBlock.AXIS, Direction.Axis.Y));
		BlockPos absLog = helper.absolutePos(relLog);

		// Adult gecko starts on grass beside the 1-block vertical hollow log -> must smoothly climb outer bark & enter!
		GeckoEntity adultGecko = helper.spawn(ModEntities.GECKO, new BlockPos(1, 2, 3));
		adultGecko.setHomeHollowLogPos(absLog);

		// Baby gecko starts directly on the 2px rim of the 1-block vertical hollow log while parent is ~3.5 blocks away
		// (triggers StrictFollowParentGoal!) -> must STILL cleanly glide off the 2px rim in <35 ticks!
		GeckoEntity babyGecko = helper.spawn(ModEntities.GECKO, new BlockPos(3, 3, 3));
		babyGecko.setBaby(true);
		babyGecko.setPos(absLog.getX() + 0.5D, absLog.getY() + 1.0D, absLog.getZ() + 0.08D);

		boolean[] adultEntered = { false };
		boolean[] babyLeftRim = { false };
		int[] babyRimTicks = { 0 };

		helper.onEachTick(() -> {
			if (adultGecko.isInsideHollowLog()) {
				adultEntered[0] = true;
			}
			boolean babyOnRim = babyGecko.blockPosition().getX() == absLog.getX()
				&& babyGecko.blockPosition().getZ() == absLog.getZ()
				&& babyGecko.getY() >= absLog.getY() + 0.85D;
			if (babyOnRim) {
				babyRimTicks[0]++;
				if (babyRimTicks[0] > 35) {
					helper.fail("Baby gecko lingered on 1-block vertical hollow log rim for >35 ticks at " + babyGecko.position());
				}
			} else {
				babyLeftRim[0] = true;
				babyRimTicks[0] = 0;
			}
		});

		helper.succeedWhen(() -> {
			if (!adultEntered[0] || !babyLeftRim[0]) {
				helper.fail("Expected adult gecko to climb smoothly into 1-block vertical hollow log and baby to leave rim"
					+ " (adultEntered=" + adultEntered[0] + ", babyLeftRim=" + babyLeftRim[0]
					+ ", adultPos=" + adultGecko.position() + ", babyPos=" + babyGecko.position() + ")");
			}
		});
	}
}
