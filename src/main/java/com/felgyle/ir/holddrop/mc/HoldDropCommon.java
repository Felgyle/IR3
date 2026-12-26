package com.felgyle.ir.holddrop.mc;

import com.felgyle.ir.holddrop.Heavy;
import com.felgyle.ir.holddrop.RuleLog;
import com.felgyle.ir.registry.ModEntities;
import java.nio.file.Path;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Fabric server/common initializer for Hold Drop to Throw KKP integrated into IR³.
 */
public final class HoldDropCommon {
	private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("c:bosses"));

	private HoldDropCommon() {
	}

	public static void initialize() {
		Loader.State.it = new FabricLoaderImpl();
		Heavy.facts = HeavyFacts::of;

		PayloadTypeRegistry.serverboundPlay().register(Net.Payload.TYPE, Net.Payload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Net.Payload.TYPE, Net.Payload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Net.Payload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			Object message = payload.message();
			if (message != null) {
				context.server().execute(() -> Net.fromPlayer(player, message));
			}
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> RuleSync.loggedIn(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Throwing.loggedOut(handler.getPlayer().getUUID());
			RuleSync.loggedOut(handler.getPlayer().getUUID());
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Stun.tick();
			RuleSync.tick(server);
		});

		ServerLifecycleEvents.SERVER_STARTED.register(Throwing::useWorld);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RuleLog.closeAll();
			Throwing.useWorld(null);
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> RuleSync.commands(dispatcher));
	}

	private static final class FabricLoaderImpl implements Loader {
		@Override
		public Path configDir() {
			return FabricLoader.getInstance().getConfigDir();
		}

		@Override
		public EntityType<ThrownWeapon> weapon() {
			return ModEntities.THROWN_WEAPON;
		}

		@Override
		public EntityType<ThrownThing> thing() {
			return ModEntities.THROWN_THING;
		}

		@Override
		public boolean hasMod(final ServerPlayer player) {
			return ServerPlayNetworking.canSend(player, Net.Payload.TYPE);
		}

		@Override
		public void toPlayer(final ServerPlayer player, final Object message) {
			if (ServerPlayNetworking.canSend(player, Net.Payload.TYPE)) {
				ServerPlayNetworking.send(player, Net.Payload.of(message));
			}
		}

		@Override
		public void toWatchers(final ServerPlayer player, final Object message) {
			Net.Payload payload = Net.Payload.of(message);
			for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
				if (watcher != player && ServerPlayNetworking.canSend(watcher, Net.Payload.TYPE)) {
					ServerPlayNetworking.send(watcher, payload);
				}
			}
		}

		@Override
		public boolean mayDrop(final ItemStack stack, final ServerPlayer player) {
			return true;
		}

		@Override
		public boolean useOnBlockRefused(final ServerPlayer player, final BlockPos pos, final BlockHitResult hit) {
			return false;
		}

		@Override
		public boolean interactRefused(final ServerPlayer player, final Mob target) {
			return false;
		}

		@Override
		public boolean tameRefused(final Animal animal, final ServerPlayer player) {
			return false;
		}

		@Override
		public boolean isBoss(final EntityType<?> type) {
			return type == EntityTypes.ENDER_DRAGON
				|| type == EntityTypes.WITHER
				|| type == EntityTypes.WARDEN
				|| type == EntityTypes.ELDER_GUARDIAN
				|| BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(BOSSES);
		}

		@Override
		public Fluid fluidOf(final BucketItem bucket) {
			return bucket.getContent();
		}

		@Override
		public boolean pour(
			final BucketItem bucket,
			final Player player,
			final ServerLevel level,
			final BlockPos pos,
			final BlockHitResult hit,
			final ItemStack stack
		) {
			return bucket.emptyContents(player, level, pos, hit);
		}

		@Override
		public ItemStack remainder(final ItemStack stack) {
			ItemStackTemplate rem = stack.getItem().getCraftingRemainder();
			return rem != null ? rem.create() : ItemStack.EMPTY;
		}

		@Override
		public ItemAttributeModifiers modifiers(final ItemStack stack) {
			return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		}

		@Override
		public String modName(final String namespace) {
			return FabricLoader.getInstance()
				.getModContainer(namespace)
				.map(mod -> mod.getMetadata().getName())
				.orElse(namespace);
		}

		@Override
		public @Nullable Item spawnEgg(final EntityType<?> type) {
			for (Item item : BuiltInRegistries.ITEM) {
				if (item instanceof SpawnEggItem egg) {
					ItemStack stack = new ItemStack(egg);
					if (egg.getType(stack) == type) {
						return egg;
					}
				}
			}
			return null;
		}
	}
}
