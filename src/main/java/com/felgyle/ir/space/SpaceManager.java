package com.felgyle.ir.space;

import com.felgyle.ir.IndustrialReNew;
import com.felgyle.ir.mail.MailDeliveryManager;
import com.felgyle.ir.registry.ModBlocks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Holder;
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

	public static final class SpaceMeta {
		public long generationNonce = 0L;
		public List<Long> populatedDomes = new ArrayList<>();
	}

	private static final Map<UUID, PlayerHistory> HISTORY = new HashMap<>();
	private static final Map<UUID, Boolean> LAST_SUFFOCATING = new HashMap<>();
	private static final Map<UUID, Boolean> LAST_BREATHABLE_ROOM = new HashMap<>();
	private static final Set<Long> POPULATED_DOMES = new HashSet<>();
	private static final Map<Long, BiomeDomeBuilder.DomeSpec> WAITING_DOMES = new LinkedHashMap<>();
	private static final Deque<BiomeDomeBuilder.DomeSpec> PENDING_POPULATE_DOMES = new ArrayDeque<>();
	private static final List<UUID> PENDING_WIPE_RETURN = new ArrayList<>();
	private static int pendingWipeCountdown = -1;
	private static @Nullable UUID pendingWipeInitiator;
	private static long generationNonce = 0L;
	private static long tickCounter = 0L;
	private static @Nullable Path historyFile;
	private static @Nullable Path metaFile;

	private SpaceManager() {
	}

	public static long getGenerationNonce() {
		return generationNonce;
	}

	public static void loadMetaFromWorldRoot(final Path worldRoot) {
		metaFile = worldRoot.resolve("ir_space_meta.json");
		POPULATED_DOMES.clear();
		generationNonce = 0L;
		if (!Files.exists(metaFile)) {
			return;
		}
		try {
			String raw = Files.readString(metaFile, StandardCharsets.UTF_8);
			SpaceMeta meta = GSON.fromJson(raw, SpaceMeta.class);
			if (meta != null) {
				generationNonce = meta.generationNonce;
				if (meta.populatedDomes != null) {
					POPULATED_DOMES.addAll(meta.populatedDomes);
				}
			}
		} catch (IOException | RuntimeException ex) {
			IndustrialReNew.LOGGER.warn("Failed to load ir_space_meta.json: {}", ex.getMessage());
		}
	}

	private static void saveMeta() {
		if (metaFile == null) {
			return;
		}
		try {
			SpaceMeta meta = new SpaceMeta();
			meta.generationNonce = generationNonce;
			meta.populatedDomes = new ArrayList<>(POPULATED_DOMES);
			Files.writeString(metaFile, GSON.toJson(meta), StandardCharsets.UTF_8);
		} catch (IOException ex) {
			IndustrialReNew.LOGGER.warn("Failed to save ir_space_meta.json: {}", ex.getMessage());
		}
	}

	public static void initialize() {
		SpaceConfig.load();
		GlassHelmetSupport.initialize();
		SpaceDimensions.register();

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			HISTORY.clear();
			LAST_SUFFOCATING.clear();
			LAST_BREATHABLE_ROOM.clear();
			WAITING_DOMES.clear();
			PENDING_POPULATE_DOMES.clear();
			PENDING_WIPE_RETURN.clear();
			pendingWipeCountdown = -1;
			pendingWipeInitiator = null;
			Path root = server.getWorldPath(LevelResource.ROOT);
			historyFile = root.resolve("ir_space_history.json");
			loadHistory();
			if (metaFile == null || !metaFile.equals(root.resolve("ir_space_meta.json"))) {
				loadMetaFromWorldRoot(root);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			saveHistory();
			saveMeta();
			HISTORY.clear();
			LAST_SUFFOCATING.clear();
			LAST_BREATHABLE_ROOM.clear();
			POPULATED_DOMES.clear();
			WAITING_DOMES.clear();
			PENDING_POPULATE_DOMES.clear();
			PENDING_WIPE_RETURN.clear();
			pendingWipeCountdown = -1;
			pendingWipeInitiator = null;
		});
		ServerChunkEvents.CHUNK_LOAD.register(SpaceManager::onChunkLoaded);
		ServerTickEvents.END_SERVER_TICK.register(SpaceManager::onServerTick);
	}

	private static void onChunkLoaded(final ServerLevel level, final LevelChunk chunk, final boolean generated) {
		if (!SpaceDimensions.isSpace(level) || !SpaceConfig.get().enableBiomeDomes) {
			return;
		}
		if (!(level.getChunkSource().getGenerator() instanceof SpaceChunkGenerator gen)) {
			return;
		}
		List<Holder<Biome>> biomes = gen.getDomeBiomes();
		if (biomes.isEmpty()) {
			return;
		}
		int minX = chunk.getPos().x() << 4;
		int minZ = chunk.getPos().z() << 4;
		int maxX = minX + 15;
		int maxZ = minZ + 15;
		int span = SpaceConfig.get().domeGridChunks * 16;
		int gx = Math.floorDiv(minX + 8, span);
		int gz = Math.floorDiv(minZ + 8, span);
		BiomeDomeBuilder.DomeSpec dome = BiomeDomeBuilder.domeForCell(level.getSeed(), generationNonce, gx, gz, biomes);
		if (dome == null) {
			return;
		}
		// Track the dome whenever ANY of its chunks load, and only run populateDomeMobs once its full inner
		// footprint is loaded (fixes missing witches/pillagers/animals when the center chunk loads first!).
		long key = dome.packKey();
		if (!POPULATED_DOMES.contains(key)) {
			WAITING_DOMES.putIfAbsent(key, dome);
		}
	}

	private static boolean isDomeFootprintLoaded(final ServerLevel level, final BiomeDomeBuilder.DomeSpec dome) {
		int pad = 2;
		int minCX = (dome.cx() - Math.max(4, dome.radius() - pad)) >> 4;
		int maxCX = (dome.cx() + Math.max(4, dome.radius() - pad)) >> 4;
		int minCZ = (dome.cz() - Math.max(4, dome.radius() - pad)) >> 4;
		int maxCZ = (dome.cz() + Math.max(4, dome.radius() - pad)) >> 4;
		for (int cx = minCX; cx <= maxCX; cx++) {
			for (int cz = minCZ; cz <= maxCZ; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Resets the entire ir:space dimension with a fresh generation salt while keeping the
	 * identical starter landing pad & sealed glass airlock cabin at (0, 128, 0).
	 */
	public static boolean requestWipeSpace(final MinecraftServer server, final @Nullable ServerPlayer initiator) {
		long nextSalt = ThreadLocalRandom.current().nextLong();
		if (nextSalt == generationNonce) {
			nextSalt ^= 0x9E3779B97F4A7C15L;
		}
		generationNonce = nextSalt;
		POPULATED_DOMES.clear();
		WAITING_DOMES.clear();
		PENDING_POPULATE_DOMES.clear();
		saveMeta();

		// Clear ir:space saved coordinates and mailboxes so everyone returns to the identical launch pad
		String spaceId = SpaceDimensions.SPACE_LEVEL.identifier().toString();
		for (PlayerHistory h : HISTORY.values()) {
			h.perDimension.remove(spaceId);
		}
		saveHistory();
		MailDeliveryManager.unregisterDimensionMailboxes(SpaceDimensions.SPACE_LEVEL);

		List<ServerPlayer> inSpace = new ArrayList<>();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (SpaceDimensions.isSpace(p.level())) {
				inSpace.add(p);
			}
		}
		if (inSpace.isEmpty()) {
			return executeRebuildNow(server);
		}

		// Evacuate players to Overworld first so clients cleanly flush old ir:space chunk caches!
		PENDING_WIPE_RETURN.clear();
		pendingWipeInitiator = initiator != null ? initiator.getUUID() : null;
		ServerLevel overworld = server.overworld();
		BlockPos spawn = overworld.getRespawnData().pos();
		int sy = Math.max(overworld.getMinY() + 2, overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()));
		for (ServerPlayer p : inSpace) {
			PENDING_WIPE_RETURN.add(p.getUUID());
			p.sendSystemMessage(Component.literal("Мир космоса сбрасывается и пересоздаётся...").withStyle(ChatFormatting.YELLOW));
			p.teleportTo(overworld, spawn.getX() + 0.5D, sy, spawn.getZ() + 0.5D, Set.<Relative>of(), p.getYRot(), p.getXRot(), true);
			applyGravityModifiers(p);
		}
		pendingWipeCountdown = 2;
		return true;
	}

	private static boolean executeRebuildNow(final MinecraftServer server) {
		if (server instanceof SpaceServerAccess access) {
			return access.ir$rebuildSpaceLevel(generationNonce);
		}
		return false;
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
		if (!WAITING_DOMES.isEmpty() && (tickCounter % 10L) == 0L) {
			ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
			if (spaceLevel != null) {
				var it = WAITING_DOMES.entrySet().iterator();
				while (it.hasNext()) {
					var entry = it.next();
					long key = entry.getKey();
					BiomeDomeBuilder.DomeSpec dome = entry.getValue();
					if (POPULATED_DOMES.contains(key)) {
						it.remove();
						continue;
					}
					if (isDomeFootprintLoaded(spaceLevel, dome)) {
						it.remove();
						if (POPULATED_DOMES.add(key)) {
							PENDING_POPULATE_DOMES.addLast(dome);
						}
					} else if (WAITING_DOMES.size() > 64 && spaceLevel.getChunkSource().getChunkNow(dome.cx() >> 4, dome.cz() >> 4) == null) {
						it.remove();
					}
				}
			}
		}
		if (!PENDING_POPULATE_DOMES.isEmpty()) {
			ServerLevel spaceLevel = server.getLevel(SpaceDimensions.SPACE_LEVEL);
			if (spaceLevel != null) {
				int budget = 2;
				boolean dirtyMeta = false;
				while (budget-- > 0 && !PENDING_POPULATE_DOMES.isEmpty()) {
					BiomeDomeBuilder.DomeSpec dome = PENDING_POPULATE_DOMES.pollFirst();
					if (dome != null) {
						BiomeDomeBuilder.populateDomeMobs(spaceLevel, dome);
						dirtyMeta = true;
					}
				}
				if (dirtyMeta) {
					saveMeta();
				}
			}
		}
		if (pendingWipeCountdown > 0) {
			pendingWipeCountdown--;
			if (pendingWipeCountdown == 0) {
				pendingWipeCountdown = -1;
				boolean ok = executeRebuildNow(server);
				if (ok) {
					ServerLevel fresh = server.getLevel(SpaceDimensions.SPACE_LEVEL);
					if (fresh != null) {
						for (UUID id : PENDING_WIPE_RETURN) {
							ServerPlayer p = server.getPlayerList().getPlayer(id);
							if (p != null) {
								p.teleportTo(fresh, 0.5D, SpaceDimensions.SPAWN_Y, 1.5D, Set.<Relative>of(), p.getYRot(), p.getXRot(), true);
								applyGravityModifiers(p);
								recordLocation(p);
								p.sendSystemMessage(Component.literal("Мир космоса сброшен! Стартовая платформа сохранена.").withStyle(ChatFormatting.GREEN));
							}
						}
					}
				} else if (pendingWipeInitiator != null) {
					ServerPlayer p = server.getPlayerList().getPlayer(pendingWipeInitiator);
					if (p != null) {
						p.sendSystemMessage(Component.literal("Не удалось сбросить мир космоса!").withStyle(ChatFormatting.RED));
					}
				}
				PENDING_WIPE_RETURN.clear();
				pendingWipeInitiator = null;
			}
		}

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
