package com.felgyle.ir.gametest;

import com.felgyle.ir.holddrop.LitTnt;
import com.felgyle.ir.holddrop.Rules;
import com.felgyle.ir.holddrop.ThrowMotion;
import com.felgyle.ir.holddrop.mc.AnvilWeapons;
import com.felgyle.ir.holddrop.mc.Net;
import com.felgyle.ir.holddrop.mc.Throwing;
import com.felgyle.ir.holddrop.mc.ThrownThing;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import com.felgyle.ir.registry.ModEntities;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Verifies Hold Drop to Throw KKP integration: item classification, heavy/long detection,
 * Loyalty/Channeling weapon enchanting (anvil + /enchant, NOT enchanting table primary),
 * LitTnt/ThrowMotion math, entities, network codec round-trip, and /holddrop command.
 */
public final class HoldDropGameTest {
	@GameTest(maxTicks = 20)
	public void holdDropCoreMechanicsAndNetwork(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();

		// 1. Item kind classification
		if (Throwing.kindOf(new ItemStack(Items.DIAMOND_SWORD)) != Throwing.Kind.WEAPON) {
			helper.fail("Expected DIAMOND_SWORD -> WEAPON");
			return;
		}
		if (Throwing.kindOf(new ItemStack(Items.TRIDENT)) != Throwing.Kind.TRIDENT) {
			helper.fail("Expected TRIDENT -> TRIDENT");
			return;
		}
		if (Throwing.kindOf(new ItemStack(Items.BRICK)) != Throwing.Kind.BRICK) {
			helper.fail("Expected BRICK -> BRICK");
			return;
		}
		if (Throwing.kindOf(new ItemStack(Items.WATER_BUCKET)) != Throwing.Kind.BUCKET) {
			helper.fail("Expected WATER_BUCKET -> BUCKET");
			return;
		}
		if (Throwing.kindOf(new ItemStack(Items.LEAD)) != Throwing.Kind.LEAD) {
			helper.fail("Expected LEAD -> LEAD");
			return;
		}
		if (Throwing.kindOf(new ItemStack(Items.TNT)) != Throwing.Kind.BLOCK) {
			helper.fail("Expected TNT -> BLOCK");
			return;
		}
		if (!Throwing.isLong(new ItemStack(Items.TRIDENT), List.of(), List.of())) {
			helper.fail("Expected TRIDENT to be detected as long weapon");
			return;
		}

		// 2. Anvil / /enchant accepts Loyalty & Channeling on swords, while enchanting table primary remains false
		Enchantment loyalty = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOYALTY).value();
		Enchantment channeling = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.CHANNELING).value();
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		if (!AnvilWeapons.allows(loyalty, sword) || !loyalty.canEnchant(sword)) {
			helper.fail("Expected Loyalty to be allowed on DIAMOND_SWORD via Anvil / /enchant");
			return;
		}
		if (!AnvilWeapons.allows(channeling, sword) || !channeling.canEnchant(sword)) {
			helper.fail("Expected Channeling to be allowed on DIAMOND_SWORD via Anvil / /enchant");
			return;
		}
		if (loyalty.isPrimaryItem(sword)) {
			helper.fail("Expected Loyalty NOT to be offered as primary enchanting-table enchantment on DIAMOND_SWORD");
			return;
		}

		// 3. LitTnt & ThrowMotion keyframe checks
		if (LitTnt.lightTicks(6) < 12.0F || LitTnt.fuseTicks(50) != 100) {
			helper.fail("Unexpected LitTnt tick calculations");
			return;
		}
		if (ThrowMotion.heave(0.8F, -1.0F, 10.0F, 1.0F).length != 11
			|| ThrowMotion.javelinBody(1.0F, 2.0F, 10.0F).length != 13) {
			helper.fail("Unexpected ThrowMotion pose vector lengths");
			return;
		}

		// 4. Entities construct cleanly
		ThrownWeapon weapon = ModEntities.THROWN_WEAPON.create(level, EntitySpawnReason.EVENT);
		ThrownThing thing = ModEntities.THROWN_THING.create(level, EntitySpawnReason.EVENT);
		if (weapon == null || thing == null) {
			helper.fail("Failed to create THROWN_WEAPON or THROWN_THING entity");
			return;
		}
		weapon.discard();
		thing.discard();

		// 5. Net.Payload codec round-trip
		for (Object msg : List.of(
			new Net.Charge(true),
			new Net.Throw(3, 0.85F),
			new Net.Pose(42, (byte) 2),
			new Net.SetRule("aimGuide", 1),
			new Net.SetList("noPlace", "minecraft:tnt", true),
			new Net.RulesNow(Throwing.rules().values(), true, "Felgyle", 5L),
			new Net.ListsNow(List.of(List.of("minecraft:tnt"), List.of()))
		)) {
			FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
			Net.Payload.STREAM_CODEC.encode(buf, Net.Payload.of(msg));
			Net.Payload decoded = Net.Payload.STREAM_CODEC.decode(buf);
			if (decoded.message() == null || decoded.message().getClass() != msg.getClass()) {
				helper.fail("Failed Net.Payload round-trip for " + msg.getClass().getSimpleName());
				return;
			}
		}

		// 6. /holddrop command registered
		if (level.getServer().getCommands().getDispatcher().getRoot().getChild("holddrop") == null) {
			helper.fail("Expected /holddrop command to be registered");
			return;
		}

		// 7. Rules table sanity + creativeKeepThrown toggle
		if (Rules.KEYS.size() != Rules.DEFAULTS.length || Rules.KEYS.size() != Throwing.rules().values().length) {
			helper.fail("Rules.KEYS / DEFAULTS / values length mismatch");
			return;
		}
		if (!Rules.KEYS.contains("creativeKeepThrown") || !Rules.isSwitch("creativeKeepThrown")) {
			helper.fail("Expected creativeKeepThrown switch rule to exist");
			return;
		}
		boolean prevCreativeKeep = Throwing.rules().creativeKeepThrown;
		Throwing.rules().set("creativeKeepThrown", prevCreativeKeep ? 0 : 1, "gametest");
		if (Throwing.rules().creativeKeepThrown == prevCreativeKeep) {
			helper.fail("Expected creativeKeepThrown rule to toggle");
			return;
		}
		Throwing.rules().set("creativeKeepThrown", prevCreativeKeep ? 1 : 0, "gametest");

		helper.succeed();
	}
}
