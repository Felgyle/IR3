package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.Settings;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Platform bridge for Hold Drop to Throw KKP inside IR³ (split main/client source sets).
 */
public interface Loader {
	final class State {
		public static volatile Loader it;
		public static volatile @Nullable Client client;
		public static volatile @Nullable Settings clientSettings;

		private State() {
		}
	}

	static Loader get() {
		return State.it;
	}

	static @Nullable Client client() {
		return State.client;
	}

	static @Nullable Settings clientSettings() {
		return State.clientSettings;
	}

	static boolean animates() {
		Settings s = State.clientSettings;
		return s == null || s.animation;
	}

	static int firstHandsMode() {
		Settings s = State.clientSettings;
		return s == null ? 0 : s.fpHands;
	}

	Path configDir();

	EntityType<ThrownWeapon> weapon();

	EntityType<ThrownThing> thing();

	boolean hasMod(ServerPlayer player);

	void toPlayer(ServerPlayer player, Object message);

	void toWatchers(ServerPlayer player, Object message);

	boolean mayDrop(ItemStack stack, ServerPlayer player);

	boolean useOnBlockRefused(ServerPlayer player, BlockPos pos, BlockHitResult hit);

	boolean interactRefused(ServerPlayer player, Mob target);

	boolean tameRefused(Animal animal, ServerPlayer player);

	boolean isBoss(EntityType<?> type);

	Fluid fluidOf(BucketItem bucket);

	boolean pour(BucketItem bucket, Player player, ServerLevel level, BlockPos pos, BlockHitResult hit, ItemStack stack);

	ItemStack remainder(ItemStack stack);

	ItemAttributeModifiers modifiers(ItemStack stack);

	String modName(String namespace);

	@Nullable Item spawnEgg(EntityType<?> type);

	interface Client {
		boolean serverHasMod();

		void toServer(Object message);

		default boolean sharedKeyFeedsBoth() {
			return true;
		}
	}
}
