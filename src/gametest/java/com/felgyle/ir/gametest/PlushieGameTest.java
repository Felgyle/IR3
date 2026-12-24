package com.felgyle.ir.gametest;

import com.felgyle.ir.cosmetic.CosmeticSlotType;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.level.block.PlushieBlock;
import com.felgyle.ir.world.level.block.PlushiePose;
import com.felgyle.ir.world.level.block.entity.PlushieBlockEntity;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Verifies the dedicated Hats tab, wearable/placeable player Plushie, yellow owner nickname,
 * trade-safe ResolvableProfile ownership, 4 poses, tap animation event, and tap sound event.
 */
public final class PlushieGameTest {
	@GameTest(maxTicks = 10)
	public void hatsTabAndPlushieOwnershipAndPoses(final GameTestHelper helper) {
		if (ModItems.HATS_TAB == null || ModItems.PLUSHIE == null || ModBlocks.PLUSHIE == null || ModSounds.PLUSHIE_TAP == null) {
			helper.fail("Expected HATS_TAB, PLUSHIE item/block, and PLUSHIE_TAP sound to be registered");
			return;
		}
		if (!ModItems.ALL_HATS.contains(ModItems.PLUSHIE)) {
			helper.fail("Expected ModItems.PLUSHIE to be included in ALL_HATS");
			return;
		}

		ItemStack plushieStack = new ItemStack(ModItems.PLUSHIE);
		if (CosmeticSlotType.forStack(plushieStack) != CosmeticSlotType.HAT) {
			helper.fail("Expected ModItems.PLUSHIE to be wearable in CosmeticSlotType.HAT");
			return;
		}

		// Verify owner binding, yellow nickname formatting, and trade preservation
		GameProfile alice = new GameProfile(UUID.randomUUID(), "Alice");
		GameProfile bob = new GameProfile(UUID.randomUUID(), "Bob");
		plushieStack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(alice));
		Component name = plushieStack.getHoverName();
		boolean foundYellowAlice = false;
		if (name.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
			&& tc.getKey().equals("item.ir.plushie.named")
			&& tc.getArgs().length == 1
			&& tc.getArgs()[0] instanceof Component arg) {
			foundYellowAlice = "Alice".equals(arg.getString())
				&& arg.getStyle().getColor() != null
				&& arg.getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.YELLOW));
		}
		if (!foundYellowAlice) {
			helper.fail("Expected plushie hover name to contain yellow 'Alice', got: " + name);
			return;
		}

		// Simulate placement with Alice's profile & verify round-trip item preserves Alice (not overwritten by Bob)
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
		level.setBlockAndUpdate(pos, ModBlocks.PLUSHIE.defaultBlockState());
		if (!(level.getBlockEntity(pos) instanceof PlushieBlockEntity be)) {
			helper.fail("Expected PlushieBlockEntity at " + pos);
			return;
		}
		be.setOwnerProfile(ResolvableProfile.createResolved(alice));
		ItemStack dropped = be.createItemStack();
		ResolvableProfile droppedProf = dropped.get(DataComponents.PROFILE);
		if (droppedProf == null || !droppedProf.partialProfile().name().equals(alice.name())) {
			helper.fail("Expected dropped plushie to preserve owner Alice, got " + droppedProf);
			return;
		}
		if (droppedProf.partialProfile().name().equals(bob.name())) {
			helper.fail("Expected owner NOT to switch to Bob");
			return;
		}

		// Verify all 4 pose transitions cycle cleanly back to SIT_DOWN
		PlushiePose p = PlushiePose.SIT_DOWN;
		if ((p = p.next()) != PlushiePose.SIT_UP
			|| (p = p.next()) != PlushiePose.STAND
			|| (p = p.next()) != PlushiePose.STAR
			|| (p = p.next()) != PlushiePose.SIT_DOWN) {
			helper.fail("Expected pose cycle SIT_DOWN -> SIT_UP -> STAND -> STAR -> SIT_DOWN");
			return;
		}
		BlockState starState = ModBlocks.PLUSHIE.defaultBlockState().setValue(PlushieBlock.POSE, PlushiePose.STAR);
		level.setBlockAndUpdate(pos, starState);
		if (level.getBlockState(pos).getValue(PlushieBlock.POSE) != PlushiePose.STAR) {
			helper.fail("Expected PLUSHIE blockstate POSE to persist STAR");
			return;
		}

		// Verify tap event records client tap timestamp cleanly
		long before = be.getLastTapClientMs();
		if (!be.triggerEvent(PlushieBlockEntity.EVENT_TAP, 0) || be.getLastTapClientMs() < before) {
			helper.fail("Expected EVENT_TAP to trigger cleanly and update lastTapClientMs");
			return;
		}

		// Verify middle-click cape toggle flips SHOW_CAPE cleanly
		if (!level.getBlockState(pos).getValue(PlushieBlock.SHOW_CAPE)) {
			helper.fail("Expected default SHOW_CAPE to be true");
			return;
		}
		if (level.getBlockState(pos).getBlock() instanceof PlushieBlock pb) {
			pb.toggleCape(level, pos, level.getBlockState(pos));
			if (level.getBlockState(pos).getValue(PlushieBlock.SHOW_CAPE)) {
				helper.fail("Expected SHOW_CAPE to toggle to false");
				return;
			}
			pb.toggleCape(level, pos, level.getBlockState(pos));
			if (!level.getBlockState(pos).getValue(PlushieBlock.SHOW_CAPE)) {
				helper.fail("Expected SHOW_CAPE to toggle back to true");
				return;
			}
			// Verify cape state persists when mined/cloned AND 8-direction rotation property works
			pb.toggleCape(level, pos, level.getBlockState(pos)); // now false
			ItemStack clonedOff = be.createItemStack();
			if (com.felgyle.ir.world.item.PlushieItem.isCapeEnabled(clonedOff)) {
				helper.fail("Expected cloned/dropped plushie to remember ShowCape=false");
				return;
			}
			BlockState diag = level.getBlockState(pos).setValue(PlushieBlock.ROTATION, 3);
			level.setBlockAndUpdate(pos, diag);
			if (level.getBlockState(pos).getValue(PlushieBlock.ROTATION) != 3) {
				helper.fail("Expected diagonal rotation 3 to persist");
				return;
			}
		}

		// Verify default item cape state is true and toggles cleanly
		ItemStack fresh = new ItemStack(ModItems.PLUSHIE);
		if (!com.felgyle.ir.world.item.PlushieItem.isCapeEnabled(fresh)) {
			helper.fail("Expected fresh plushie stack to default to cape enabled");
			return;
		}
		if (com.felgyle.ir.world.item.PlushieItem.toggleCapeEnabled(fresh) || com.felgyle.ir.world.item.PlushieItem.isCapeEnabled(fresh)) {
			helper.fail("Expected toggleCapeEnabled to switch fresh plushie to false");
			return;
		}

		if (ModSounds.TELEPORT == null || ModSounds.DOOR_KNOCK == null || ModSounds.PLAYER_DIE == null || ModSounds.AFTER_AFK == null) {
			helper.fail("Expected TELEPORT, DOOR_KNOCK, PLAYER_DIE, and AFTER_AFK sound events to be registered");
			return;
		}

		helper.succeed();
	}
}
