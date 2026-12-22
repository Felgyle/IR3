package com.felgyle.ir.gametest;

import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.space.GlassHelmetSupport;
import com.felgyle.ir.space.SpaceChunkGenerator;
import com.felgyle.ir.space.SpaceDimensions;
import com.felgyle.ir.space.SpaceManager;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Blocks;

/**
 * Automated Fabric GameTests verifying bSpace dimension, wearable Glass helmet (+1 armor),
 * breathable airlock cabin detection, Black Hole block registration, and Snail registration.
 */
public final class SpaceGameTest {
	@GameTest(maxTicks = 10)
	public void glassHelmetAndSpaceDimensionLoaded(final GameTestHelper helper) {
		ItemStack glass = new ItemStack(Items.GLASS);
		Equippable equippable = glass.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != EquipmentSlot.HEAD) {
			helper.fail("Expected vanilla minecraft:glass to be equippable in HEAD slot");
		}
		ItemAttributeModifiers attrs = glass.get(DataComponents.ATTRIBUTE_MODIFIERS);
		double[] armorBonus = {0.0D};
		if (attrs != null) {
			attrs.forEach(EquipmentSlotGroup.HEAD, (attr, mod) -> {
				if (attr.equals(Attributes.ARMOR)) {
					armorBonus[0] += mod.amount();
				}
			});
		}
		if (Math.abs(armorBonus[0] - 1.0D) > 0.001D) {
			helper.fail("Expected minecraft:glass HEAD armor bonus to be 1.0, got " + armorBonus[0]);
		}

		var server = helper.getLevel().getServer();
		ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
		if (spaceLevel == null) {
			helper.fail("Expected ir:space dimension to be registered and loaded on server");
		}
		SpaceChunkGenerator.ensureStarterPlatform(spaceLevel);
		if (spaceLevel.getBlockState(new BlockPos(0, SpaceDimensions.SPAWN_Y - 1, 0)).isAir()) {
			helper.fail("Expected starter landing pad under (0, 128, 0) in ir:space");
		}
		// Inside the sealed starter Glass Airlock cabin at (0, 129, -2) vs open space pad at (3, 129, 3)
		if (!SpaceManager.isInBreathableArea(spaceLevel, new BlockPos(0, SpaceDimensions.SPAWN_Y, -2))) {
			helper.fail("Expected sealed airlock cabin (0, 129, -2) to be breathable");
		}
		if (SpaceManager.isInBreathableArea(spaceLevel, new BlockPos(3, SpaceDimensions.SPAWN_Y, 3))) {
			helper.fail("Expected open launch pad (3, 129, 3) NOT to be breathable");
		}
		if (ModBlocks.BLACK_HOLE == Blocks.AIR || ModItems.BLACK_HOLE == Items.AIR) {
			helper.fail("Expected ir:black_hole block and item to be registered");
		}
		if (ModItems.SNAIL_SPAWN_EGG == Items.AIR) {
			helper.fail("Expected ir:snail_spawn_egg to be registered");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 10)
	public void breathableRoomDetectionWorksInChamber(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		// Build a 3x3x3 sealed glass chamber
		for (int dx = 0; dx <= 2; dx++) {
			for (int dy = 0; dy <= 3; dy++) {
				for (int dz = 0; dz <= 2; dz++) {
					boolean shell = dx == 0 || dx == 2 || dy == 0 || dy == 3 || dz == 0 || dz == 2;
					level.setBlockAndUpdate(origin.offset(dx, dy, dz), shell ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
			}
		}
		if (!SpaceManager.isInBreathableArea(level, origin.offset(1, 1, 1))) {
			helper.fail("Expected sealed 3x3 glass chamber to be detected as breathable");
		}
		// Break roof block -> leaks into vacuum!
		level.setBlockAndUpdate(origin.offset(1, 3, 1), Blocks.AIR.defaultBlockState());
		if (SpaceManager.isInBreathableArea(level, origin.offset(1, 1, 1))) {
			helper.fail("Expected open-roof chamber NOT to be detected as breathable");
		}
		helper.succeed();
	}
}
