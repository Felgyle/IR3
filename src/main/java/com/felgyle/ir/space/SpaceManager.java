package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.registry.ModBlocks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Runtime manager for bSpace + Spout + Multiverse features:
 * - Low space gravity & safer fall distance via native Attributes.GRAVITY / SAFE_FALL_DISTANCE
 * - Vacuum suffocation (vanilla underwater air bubbles + drowning damage) unless wearing Glass or inside a sealed room
 * - Black hole suction pull & instant kill on contact (skips Creative/Spectator)
 * - Persistent per-player dimension location history (Multiverse-style travel & /space back)
 */
public final class SpaceManager {
	private static final Identifier GRAVITY_MOD_ID = IndustrialReNew.id("space_gravity");
	private static final Identifier SAFE_FALL_MOD_ID = IndustrialReNew.id("space_safe_fall");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final class SavedSpot {
		public String dimension;
		public double x;
		public double y;
		public double z;
		public float yaw;
		public float pitch;

		public SavedSpot() {
		}

		public SavedSpot(final String dimension, final double x, final double y, final double z, final float yaw, final float pitch) {
			this.dimension = dimension;
			this.x = x;
			this.y = y;
			this.z = z;
			this.yaw = yaw;
			this.pitch = pitch;
		}
	}

	private static final class PlayerHistory {
		Map<String, SavedSpot> perDimension = new LinkedHashMap<>();
		@Nullable String lastSpaceDim;
		@Nullable SavedSpot lastNonSpaceSpot;
	}

	private static final Map<UUID, PlayerHistory> HISTORY = new HashMap<>();
	private static final Map<UUID, Boolean> LAST_SUFFOCATING = new HashMap<>();
	private static final Map<UUID, Boolean> LAST_BREATHABLE_ROOM = new HashMap<>();
	private static long tickCounter = 0L;
	private static @Nullable Path historyFile;

	private SpaceManager() {
	}

	public static void initialize() {
		SpaceConfig.load();
		GlassHelmetSupport.initialize();
		SpaceDimensions.register();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			HISTORY.clear();
			LAST_SUFFOCATING.clear();
			LAST_BREATHABLE_ROOM.clear();
			historyFile = server.getWorldPath(LevelResource.ROOT).resolve("ir_space_history.json");
			loadHistory();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			saveHistory();
			HISTORY.clear();
			LAST_SUFFOCATING.clear();
			LAST_BREATHABLE_ROOM.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(SpaceManager::onServerTick);
	}

	private static void loadHistory() {
		if (historyFile == null || !Files.exists(historyFile)) {
			return;
		}
		try {
			String raw = Files.readString(historyFile, StandardCharsets.UTF_8);
			Map<?, ?> root = GSON.fromJson(raw, Map.class);
			if (root == null) {
				return;
			}
			for (Map.Entry<?, ?> entry : root.entrySet()) {
				UUID id = UUID.fromString(String.valueOf(entry.getKey()));
				PlayerHistory h = GSON.fromJson(GSON.toJson(entry.getValue()), PlayerHistory.class);
				if (h != null) {
					if (h.perDimension == null) {
						h.perDimension = new LinkedHashMap<>();
					}
					HISTORY.put(id, h);
				}
			}
		} catch (IOException | RuntimeException ex) {
			IndustrialReNew.LOGGER.warn("Failed to load ir_space_history.json: {}", ex.getMessage());
		}
	}

	private static void saveHistory() {
		if (historyFile == null) {
			return;
		}
		try {
			Map<String, PlayerHistory> out = new LinkedHashMap<>();
			for (Map.Entry<UUID, PlayerHistory> e : HISTORY.entrySet()) {
				out.put(e.getKey().toString(), e.getValue());
			}
			Files.writeString(historyFile, GSON.toJson(out), StandardCharsets.UTF_8);
		} catch (IOException ex) {
			IndustrialReNew.LOGGER.warn("Failed to save ir_space_history.json: {}", ex.getMessage());
		}
	}

	private static PlayerHistory historyOf(final UUID playerId) {
		return HISTORY.computeIfAbsent(playerId, ignored -> new PlayerHistory());
	}

	public static void recordLocation(final ServerPlayer player) {
		PlayerHistory h = historyOf(player.getUUID());
		String dimStr = player.level().dimension().identifier().toString();
		SavedSpot spot = new SavedSpot(dimStr, player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		h.perDimension.put(dimStr, spot);
		if (SpaceDimensions.isSpace(player.level())) {
			h.lastSpaceDim = dimStr;
		} else {
			h.lastNonSpaceSpot = spot;
		}
		saveHistory();
	}

	public static boolean teleportToDimension(final ServerPlayer player, final ResourceKey<Level> targetKey) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return false;
		}
		ServerLevel targetLevel = server.getLevel(targetKey);
		if (targetLevel == null) {
			return false;
		}

		// Save current position before jumping
		recordLocation(player);
		PlayerHistory h = historyOf(player.getUUID());
		String targetId = targetKey.identifier().toString();
		SavedSpot saved = h.perDimension.get(targetId);

		double tx;
		double ty;
		double tz;
		float yaw = player.getYRot();
		float pitch = player.getXRot();

		if (saved != null) {
			tx = saved.x;
			ty = saved.y;
			tz = saved.z;
			yaw = saved.yaw;
			pitch = saved.pitch;
		} else if (targetKey.equals(SpaceDimensions.SPACE_LEVEL)) {
			SpaceChunkGenerator.ensureStarterPlatform(targetLevel);
			tx = 0.5D;
			ty = SpaceDimensions.SPAWN_Y;
			tz = 1.5D; // Standing right on the Launch Pad outside the glass airlock cabin!
		} else if (targetKey.equals(Level.OVERWORLD)) {
			BlockPos spawn = targetLevel.getRespawnData().pos();
			int sy = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
			tx = spawn.getX() + 0.5D;
			ty = Math.max(targetLevel.getMinY() + 2, sy);
			tz = spawn.getZ() + 0.5D;
		} else if (targetKey.equals(Level.END)) {
			tx = 100.5D;
			ty = 49.0D;
			tz = 0.5D;
		} else {
			BlockPos spawn = targetLevel.getRespawnData().pos();
			tx = spawn.getX() + 0.5D;
			ty = targetKey.equals(Level.NETHER) ? 68.0D : Math.max(64.0D, targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()));
			tz = spawn.getZ() + 0.5D;
		}

		boolean ok = player.teleportTo(targetLevel, tx, ty, tz, Set.<Relative>of(), yaw, pitch, true);
		if (ok) {
			applyGravityModifiers(player);
			if (targetKey.equals(SpaceDimensions.SPACE_LEVEL)) {
				SpaceChunkGenerator.ensureStarterPlatform(targetLevel);
			}
			recordLocation(player);
		}
		return ok;
	}

	/**
	 * /space back: quickly returns to Space when outside it (or back to the previous world when already in Space!).
	 */
	public static @Nullable ResourceKey<Level> resolveBackTarget(final ServerPlayer player) {
		if (!SpaceDimensions.isSpace(player.level())) {
			return SpaceDimensions.SPACE_LEVEL;
		}
		PlayerHistory h = historyOf(player.getUUID());
		if (h.lastNonSpaceSpot != null && h.lastNonSpaceSpot.dimension != null) {
			Identifier id = Identifier.tryParse(h.lastNonSpaceSpot.dimension);
			if (id != null) {
				return ResourceKey.create(Registries.DIMENSION, id);
			}
		}
		return Level.OVERWORLD;
	}

	/**
	 * Called by LivingEntitySpaceMixin: true when a survival/adventure player is in Space vacuum without Glass helmet
	 * and outside a sealed breathable room -> drains vanilla air bubbles & applies drowning damage!
	 */
	public static boolean isSuffocatingInSpace(final LivingEntity entity) {
		if (!(entity instanceof Player player)) {
			return false;
		}
		if (!SpaceDimensions.isSpace(player.level())) {
			return false;
		}
		if (player.isCreative() || player.isSpectator()) {
			return false;
		}
		SpaceConfig cfg = SpaceConfig.get();
		if (!cfg.requireGlassHelmetInSpace) {
			return false;
		}
		if (GlassHelmetSupport.isWearingGlassHelmet(player)) {
			return false;
		}
		if (isInBreathableArea(player.level(), player.blockPosition())) {
			return false;
		}
		return true;
	}

	public static boolean isProtectedUnderwater(final LivingEntity entity) {
		return SpaceConfig.get().stopDrowningWithGlass && GlassHelmetSupport.isWearingGlassHelmet(entity);
	}

	/**
	 * bSpace-faithful breathable room detector:
	 * Returns true if the player stands inside a sealed roofed space with ceiling height <= maxRoomHeight (5).
	 */
	public static boolean isInBreathableArea(final Level level, final BlockPos startPos) {
		int maxH = SpaceConfig.get().maxRoomHeight;
		BlockPos feet = startPos;
		BlockPos head = startPos.above();
		if (!hasCeilingWithin(level, head, maxH)) {
			return false;
		}
		if (!hasFloorWithin(level, feet, 4)) {
			return false;
		}
		// Bounded horizontal BFS (up to 160 columns) to confirm walls seal the chamber from vacuum!
		Set<BlockPos> visited = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(head);
		visited.add(head);
		while (!queue.isEmpty()) {
			BlockPos cur = queue.poll();
			if (visited.size() > 160) {
				// Large open hall or leaked roof/wall
				return false;
			}
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos next = cur.relative(dir);
				if (visited.contains(next)) {
					continue;
				}
				BlockState st = level.getBlockState(next);
				if (!st.getCollisionShape(level, next).isEmpty() || st.is(Blocks.GLASS) || st.getBlock() instanceof DoorBlock) {
					continue;
				}
				// Allow doorway to act as an airlock seal if player is enclosed on other sides? Check ceiling:
				if (!hasCeilingWithin(level, next, maxH)) {
					return false;
				}
				visited.add(next);
				queue.add(next);
			}
		}
		return true;
	}

	private static boolean hasCeilingWithin(final Level level, final BlockPos pos, final int maxHeight) {
		for (int dy = 1; dy <= maxHeight; dy++) {
			BlockState st = level.getBlockState(pos.above(dy));
			if (!st.isAir() && !st.is(Blocks.BARRIER) && !st.getCollisionShape(level, pos.above(dy)).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasFloorWithin(final Level level, final BlockPos pos, final int maxDepth) {
		for (int dy = 0; dy <= maxDepth; dy++) {
			BlockState st = level.getBlockState(pos.below(dy));
			if (!st.isAir() && !st.getCollisionShape(level, pos.below(dy)).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static void applyGravityModifiers(final ServerPlayer player) {
		boolean inSpace = SpaceDimensions.isSpace(player.level());
		AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
		AttributeInstance safeFall = player.getAttribute(Attributes.SAFE_FALL_DISTANCE);
		if (gravity != null) {
			boolean hasMod = gravity.hasModifier(GRAVITY_MOD_ID);
			if (inSpace && !hasMod) {
				double delta = SpaceConfig.get().spaceGravityMultiplier - 1.0D; // e.g., 0.28 - 1.0 = -0.72
				gravity.addTransientModifier(new AttributeModifier(GRAVITY_MOD_ID, delta, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else if (!inSpace && hasMod) {
				gravity.removeModifier(GRAVITY_MOD_ID);
			}
		}
		if (safeFall != null) {
			boolean hasMod = safeFall.hasModifier(SAFE_FALL_MOD_ID);
			if (inSpace && !hasMod) {
				double delta = SpaceConfig.get().spaceSafeFallMultiplier - 1.0D;
				safeFall.addTransientModifier(new AttributeModifier(SAFE_FALL_MOD_ID, delta, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else if (!inSpace && hasMod) {
				safeFall.removeModifier(SAFE_FALL_MOD_ID);
			}
		}
	}

	private static void onServerTick(final MinecraftServer server) {
		tickCounter++;
		boolean scanBlackHoles = SpaceConfig.get().blackHolesEnabled && (tickCounter % 4L) == 0L;
		boolean checkNotices = (tickCounter % 10L) == 0L;

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			applyGravityModifiers(player);
			boolean inSpace = SpaceDimensions.isSpace(player.level());
			if (!inSpace) {
				LAST_SUFFOCATING.remove(player.getUUID());
				LAST_BREATHABLE_ROOM.remove(player.getUUID());
				continue;
			}

			// Friendly status messages when entering/leaving vacuum or sealed room
			if (checkNotices && !player.isCreative() && !player.isSpectator()) {
				boolean wearingGlass = GlassHelmetSupport.isWearingGlassHelmet(player);
				boolean inRoom = !wearingGlass && isInBreathableArea(player.level(), player.blockPosition());
				boolean suffocating = SpaceConfig.get().requireGlassHelmetInSpace && !wearingGlass && !inRoom;

				Boolean prevSuff = LAST_SUFFOCATING.put(player.getUUID(), suffocating);
				if (suffocating && (prevSuff == null || !prevSuff)) {
					player.sendOverlayMessage(
						Component.literal("Вы в вакууме! Наденьте стекло на голову или войдите в гермоотсек!").withStyle(ChatFormatting.RED)
					);
				}
				Boolean prevRoom = LAST_BREATHABLE_ROOM.put(player.getUUID(), inRoom);
				if (inRoom && (prevRoom == null || !prevRoom)) {
					player.sendOverlayMessage(
						Component.literal("Герметичный отсек — есть кислород").withStyle(ChatFormatting.GREEN)
					);
				}
			}

			// Black hole suction & event horizon kill (skip Creative/Spectator)
			if (scanBlackHoles && !player.isCreative() && !player.isSpectator() && player.level() instanceof ServerLevel sl) {
				tickBlackHoleNearPlayer(sl, player);
			}
		}
	}

	private static void tickBlackHoleNearPlayer(final ServerLevel level, final ServerPlayer player) {
		int radius = SpaceConfig.get().blackHolePullRadius;
		BlockPos origin = player.blockPosition();
		BlockPos closest = null;
		double bestDistSq = Double.MAX_VALUE;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = -radius; dx <= radius; dx += 1) {
			for (int dy = -radius; dy <= radius; dy += 1) {
				for (int dz = -radius; dz <= radius; dz += 1) {
					double dSq = dx * dx + dy * dy + dz * dz;
					if (dSq > radius * radius || dSq >= bestDistSq) {
						continue;
					}
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (level.isLoaded(cursor) && level.getBlockState(cursor).is(ModBlocks.BLACK_HOLE)) {
						bestDistSq = dSq;
						closest = cursor.immutable();
					}
				}
			}
		}

		if (closest == null) {
			return;
		}
		Vec3 center = Vec3.atCenterOf(closest);
		Vec3 delta = center.subtract(player.position());
		double dist = delta.length();
		if (dist < 1.1D) {
			player.sendSystemMessage(Component.literal("Чёрная дыра! Вы поглощены горизонтом событий.").withStyle(ChatFormatting.DARK_PURPLE));
			player.hurtServer(level, player.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
			return;
		}
		// Swirling suction pull scaled by inverse distance!
		double strength = Math.min(0.28D, 0.95D / Math.max(2.0D, dist));
		Vec3 pull = delta.normalize().scale(strength);
		player.push(pull.x, pull.y, pull.z);
		player.syncVelocity = true;

		// Pull nearby mobs & dropped items toward the event horizon as well (SpoutBlackHoleChaosRunnable)
		AABB pullBox = new AABB(center, center).inflate(radius);
		for (Entity target : level.getEntities(player, pullBox, e -> (e instanceof LivingEntity && !(e instanceof Player)) || e instanceof ItemEntity)) {
			Vec3 td = center.subtract(target.position());
			double tDist = td.length();
			if (tDist < 1.05D) {
				if (target instanceof LivingEntity le) {
					le.hurtServer(level, target.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
				} else {
					target.discard();
				}
			} else if (tDist <= radius) {
				double tStrength = Math.min(0.25D, 0.85D / Math.max(2.0D, tDist));
				Vec3 tPull = td.normalize().scale(tStrength);
				target.push(tPull.x, tPull.y, tPull.z);
				target.syncVelocity = true;
			}
		}

		if ((tickCounter % 8L) == 0L) {
			level.sendParticles(ParticleTypes.PORTAL, center.x, center.y, center.z, 8, 1.2D, 1.2D, 1.2D, 0.3D);
		}
	}
}
