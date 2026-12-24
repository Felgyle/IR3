package com.felgyle.ir.mail;

import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.entity.CharredPigeonEntity;
import com.felgyle.ir.world.entity.CourierBatEntity;
import com.felgyle.ir.world.entity.PigeonEntity;
import com.felgyle.ir.world.entity.SnailEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Global postal delivery system for Envelope:
 * - Strictly requires at least 1 courier food item in Sun, Moon, or Snail slot when sending from a Mailbox
 * - Smart food-slot courier selection: Moon slot -> Bat, Sun slot -> Pigeon, Snail slot -> Snail
 * - Live physical route when the target mailbox is within the 4 nearest chunks (Chebyshev <= 4) and ticking;
 *   otherwise uses a fast takeoff & swoop-in animation so couriers never stall across long distances
 * - Existing nearby pigeons, charred pigeons, bats, and snails return home and revert to normal mobs after
 *   delivery; only temporary couriers spawned from food disappear after finishing!
 */
public final class MailDeliveryManager {
	public static final int COURIER_PIGEON = 0;
	public static final int COURIER_BAT = 1;
	public static final int COURIER_CHARRED = 2;
	public static final int COURIER_SNAIL = 3;

	/** Maximum Chebyshev chunk distance for live obstacle-avoiding courier flight/crawling. */
	public static final int LIVE_ROUTE_MAX_CHUNKS = 4;

	public enum DispatchStatus {
		SENT,
		SENT_BARRICADED_LETTER,
		SENT_BARRICADED_PACKAGE,
		SENT_BARRICADED_TRADE,
		MAILBOX_FULL,
		NO_ADDRESS,
		NO_FOOD_DAY,
		NO_FOOD_NIGHT,
		NO_FOOD_NETHER,
		NOT_FOUND;

		public boolean isSent() {
			return this == SENT
				|| this == SENT_BARRICADED_LETTER
				|| this == SENT_BARRICADED_PACKAGE
				|| this == SENT_BARRICADED_TRADE;
		}
	}

	/**
	 * Returns true if {@code a} and {@code b} are within the 4 nearest chunks (Chebyshev distance <= 4).
	 */
	public static boolean isWithinLiveRouteRange(final BlockPos a, final BlockPos b) {
		int dx = Math.abs((a.getX() >> 4) - (b.getX() >> 4));
		int dz = Math.abs((a.getZ() >> 4) - (b.getZ() >> 4));
		return Math.max(dx, dz) <= LIVE_ROUTE_MAX_CHUNKS;
	}

	/**
	 * Checks whether all 6 cardinal sides around a mailbox block are obstructed by colliding blocks.
	 */
	public static boolean isMailboxBarricaded(final ServerLevel level, final BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		for (Direction dir : Direction.values()) {
			BlockPos nb = pos.relative(dir);
			if (!level.isLoaded(nb)) {
				return false;
			}
			BlockState st = level.getBlockState(nb);
			if (st.getCollisionShape(level, nb).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private static DispatchStatus barricadedStatusFor(final ItemStack mailStack) {
		if (mailStack.is(ModItems.PAYBACK_PACKAGE) || !MailData.getPaybackNote(mailStack).isEmpty()) {
			return DispatchStatus.SENT_BARRICADED_TRADE;
		}
		if (MailData.isPackage(mailStack)) {
			return DispatchStatus.SENT_BARRICADED_PACKAGE;
		}
		return DispatchStatus.SENT_BARRICADED_LETTER;
	}

	public static void unregisterDimensionMailboxes(final ResourceKey<Level> dim) {
		MAILBOXES.entrySet().removeIf(e -> e.getValue().dimension().equals(dim));
	}

	public record MailboxRecord(ResourceKey<Level> dimension, BlockPos pos, String displayAddress) {
	}

	public record CourierInfo(int kind, int variant) {
	}

	private static final class PendingDelivery {
		final String normalizedAddress;
		final ItemStack mail;
		final long deliverTick;
		final CourierInfo courier;

		PendingDelivery(final String normalizedAddress, final ItemStack mail, final long deliverTick, final CourierInfo courier) {
			this.normalizedAddress = normalizedAddress;
			this.mail = mail;
			this.deliverTick = deliverTick;
			this.courier = courier;
		}
	}

	private static final Map<String, MailboxRecord> MAILBOXES = new LinkedHashMap<>();
	private static final List<PendingDelivery> PENDING = new ArrayList<>();
	private static long serverTickCounter = 0L;

	private MailDeliveryManager() {
	}

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			MAILBOXES.clear();
			PENDING.clear();
			PostalServiceHandler.clearCloudStorage();
			serverTickCounter = 0L;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MAILBOXES.clear();
			PENDING.clear();
			PostalServiceHandler.clearCloudStorage();
		});
		ServerTickEvents.END_SERVER_TICK.register(MailDeliveryManager::onServerTick);
	}

	public static String normalize(final String address) {
		return address == null ? "" : address.trim().toLowerCase(Locale.ROOT);
	}

	public static void registerMailbox(final ServerLevel level, final BlockPos pos, final String address) {
		String norm = normalize(address);
		if (norm.isEmpty()) {
			return;
		}
		unregisterMailboxPos(level.dimension(), pos);
		MAILBOXES.put(norm, new MailboxRecord(level.dimension(), pos.immutable(), address.trim()));
	}

	public static void unregisterMailboxPos(final ResourceKey<Level> dim, final BlockPos pos) {
		MAILBOXES.entrySet().removeIf(e -> e.getValue().dimension().equals(dim) && e.getValue().pos().equals(pos));
	}

	public static @Nullable MailboxRecord findMailbox(final String address) {
		String norm = normalize(address);
		return norm.isEmpty() ? null : MAILBOXES.get(norm);
	}

	public static List<String> getKnownAddresses() {
		List<String> list = new ArrayList<>(MAILBOXES.size());
		for (MailboxRecord rec : MAILBOXES.values()) {
			list.add(rec.displayAddress());
		}
		Collections.sort(list, String.CASE_INSENSITIVE_ORDER);
		return list;
	}

	public static void queueDirectDelivery(final String targetAddress, final ItemStack mailStack, final long delayTicks) {
		queueDirectDelivery(targetAddress, mailStack, delayTicks, new CourierInfo(COURIER_PIGEON, 0));
	}

	public static void queueDirectDelivery(
		final String targetAddress,
		final ItemStack mailStack,
		final long delayTicks,
		final CourierInfo courier
	) {
		PENDING.add(new PendingDelivery(normalize(targetAddress), mailStack.copy(), serverTickCounter + delayTicks, courier));
	}

	/**
	 * Used when handing mail directly to a live Pigeon via right-click (no mailbox food required;
	 * guarantees the exact same pigeon variant delivers the mail!).
	 */
	public static boolean dispatchMailDirectFromCourier(
		final ServerLevel originLevel,
		final BlockPos originPos,
		final ItemStack mailStack,
		final int pigeonVariant
	) {
		return dispatchInternal(originLevel, originPos, mailStack, false, new CourierInfo(COURIER_PIGEON, pigeonVariant)).isSent();
	}

	public static boolean dispatchMailDirectFromSnail(
		final ServerLevel originLevel,
		final BlockPos originPos,
		final ItemStack mailStack
	) {
		return dispatchInternal(originLevel, originPos, mailStack, false, new CourierInfo(COURIER_SNAIL, 0)).isSent();
	}

	public static boolean dispatchMail(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		return dispatchMailWithStatus(originLevel, originPos, mailStack) == DispatchStatus.SENT;
	}

	public static DispatchStatus dispatchMailWithStatus(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		return dispatchInternal(originLevel, originPos, mailStack, true, null);
	}

	private record DispatchDecision(@Nullable DispatchStatus error, int courierKind, boolean foodBoosted) {
	}

	private static DispatchDecision chooseCourierAndConsumeFood(
		final ServerLevel level,
		final BlockPos pos,
		final boolean isNether,
		final boolean isNightOrUnderground
	) {
		MailboxBlockEntity mailbox = level.getBlockEntity(pos) instanceof MailboxBlockEntity m ? m : null;
		ItemStack dayFood = mailbox != null ? mailbox.getItem(MailboxBlockEntity.DAY_FOOD_SLOT) : ItemStack.EMPTY;
		ItemStack nightFood = mailbox != null ? mailbox.getItem(MailboxBlockEntity.NIGHT_FOOD_SLOT) : ItemStack.EMPTY;
		ItemStack snailFood = mailbox != null ? mailbox.getItem(MailboxBlockEntity.SNAIL_FOOD_SLOT) : ItemStack.EMPTY;
		boolean hasDay = !dayFood.isEmpty();
		boolean hasNight = !nightFood.isEmpty();
		boolean hasSnail = !snailFood.isEmpty();

		// STRICT food check: ALWAYS require at least 1 courier food item!
		if (!hasDay && !hasNight && !hasSnail) {
			if (isNether) {
				return new DispatchDecision(DispatchStatus.NO_FOOD_NETHER, COURIER_CHARRED, false);
			}
			return new DispatchDecision(isNightOrUnderground ? DispatchStatus.NO_FOOD_NIGHT : DispatchStatus.NO_FOOD_DAY, COURIER_PIGEON, false);
		}

		if (isNether) {
			if (hasNight) {
				nightFood.shrink(1);
			} else if (hasDay) {
				dayFood.shrink(1);
			} else {
				snailFood.shrink(1);
			}
			mailbox.setChanged();
			return new DispatchDecision(null, COURIER_CHARRED, true);
		}

		if (hasSnail && !hasDay && !hasNight) {
			snailFood.shrink(1);
			mailbox.setChanged();
			return new DispatchDecision(null, COURIER_SNAIL, true);
		}
		if (hasNight && !hasDay) {
			nightFood.shrink(1);
			mailbox.setChanged();
			return new DispatchDecision(null, COURIER_BAT, true);
		}
		if (hasDay && !hasNight) {
			dayFood.shrink(1);
			mailbox.setChanged();
			return new DispatchDecision(null, COURIER_PIGEON, true);
		}
		if (isNightOrUnderground) {
			nightFood.shrink(1);
			mailbox.setChanged();
			return new DispatchDecision(null, COURIER_BAT, true);
		}
		dayFood.shrink(1);
		mailbox.setChanged();
		return new DispatchDecision(null, COURIER_PIGEON, true);
	}

	private static DispatchStatus dispatchInternal(
		final ServerLevel originLevel,
		final BlockPos originPos,
		final ItemStack mailStack,
		final boolean spawnPickupCourier,
		final @Nullable CourierInfo forcedCourier
	) {
		String address = MailData.getAddress(mailStack);
		if (address.isEmpty()) {
			return DispatchStatus.NO_ADDRESS;
		}

		boolean isNether = originLevel.dimension().equals(Level.NETHER);
		boolean isNightOrUnderground = !isNether && (!originLevel.canSeeSky(originPos.above()) || originLevel.isDarkOutside());
		int cargoType = MailData.isPackage(mailStack) ? PigeonEntity.CARGO_PACKAGE : PigeonEntity.CARGO_LETTER;

		// 1. Validate destination BEFORE consuming food or launching any courier!
		boolean isService = PostalServiceHandler.isServiceAddress(address);
		String returnAddr = "";
		MailboxRecord target = null;
		if (isService) {
			returnAddr = MailData.getSender(mailStack);
			if (returnAddr.isEmpty() && originLevel.getBlockEntity(originPos) instanceof MailboxBlockEntity originBox) {
				returnAddr = originBox.getAddress();
			}
			if (findMailbox(returnAddr) == null && !MAILBOXES.isEmpty()) {
				returnAddr = MAILBOXES.values().iterator().next().displayAddress();
			}
		} else {
			target = findMailbox(address);
			if (target == null) {
				return DispatchStatus.NOT_FOUND;
			}
		}

		// 2. Enforce food check & decide courier kind
		DispatchDecision decision;
		if (forcedCourier != null) {
			decision = new DispatchDecision(null, forcedCourier.kind(), false);
		} else {
			decision = chooseCourierAndConsumeFood(originLevel, originPos, isNether, isNightOrUnderground);
			if (decision.error() != null) {
				return decision.error();
			}
		}

		// 2b. Barricaded recipient mailbox (all 6 sides blocked): deliver immediately WITHOUT courier animation!
		if (!isService && target != null && originLevel.getServer() != null) {
			ServerLevel targetLevel = originLevel.getServer().getLevel(target.dimension());
			if (targetLevel != null && targetLevel.isLoaded(target.pos()) && isMailboxBarricaded(targetLevel, target.pos())) {
				if (targetLevel.getBlockEntity(target.pos()) instanceof MailboxBlockEntity targetBox) {
					if (!targetBox.receiveMail(mailStack)) {
						return DispatchStatus.MAILBOX_FULL;
					}
					return barricadedStatusFor(mailStack);
				}
			}
		}

		// 3. Only fly a live obstacle-avoiding route if the target mailbox is within the 4 nearest chunks and ticking!
		boolean liveRoute = !isService
			&& spawnPickupCourier
			&& target != null
			&& target.dimension().equals(originLevel.dimension())
			&& isWithinLiveRouteRange(originPos, target.pos())
			&& originLevel.isPositionEntityTicking(target.pos())
			&& originLevel.isLoaded(target.pos());

		BlockPos directTargetPos = liveRoute ? target.pos() : null;
		ItemStack directMail = liveRoute ? mailStack : ItemStack.EMPTY;

		CourierInfo actualCourier;
		if (forcedCourier != null) {
			actualCourier = forcedCourier;
		} else {
			actualCourier = spawnPickupCourier
				? summonPickupCourier(originLevel, originPos, cargoType, decision.courierKind(), decision.foodBoosted(), directTargetPos, directMail)
				: new CourierInfo(decision.courierKind(), 0);
		}

		// Fast animation delay when target mailbox is beyond 4 chunks / unloaded / remote dimension
		long flightDelay = decision.foodBoosted() ? 22L : 40L;

		if (isService) {
			List<ItemStack> responses = PostalServiceHandler.processServiceMail(originLevel, address, mailStack, returnAddr);
			for (ItemStack resp : responses) {
				queueDirectDelivery(returnAddr, resp, flightDelay + 25L, actualCourier);
			}
			return DispatchStatus.SENT;
		}

		if (!liveRoute) {
			PENDING.add(new PendingDelivery(normalize(address), mailStack.copy(), serverTickCounter + flightDelay, actualCourier));
		}
		return DispatchStatus.SENT;
	}

	private static CourierInfo summonPickupCourier(
		final ServerLevel level,
		final BlockPos originPos,
		final int cargoType,
		final int courierKind,
		final boolean foodBoosted,
		final @Nullable BlockPos directTargetPos,
		final ItemStack directMail
	) {
		double ox = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double oz = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double spawnY = findClearAirY(level, originPos, courierKind == COURIER_BAT ? 3.5D : 6.0D);

		// A. Charred Pigeon courier (Nether): reuse nearby existing charred pigeon first!
		if (courierKind == COURIER_CHARRED) {
			List<CharredPigeonEntity> charredList = level.getEntitiesOfClass(CharredPigeonEntity.class, new AABB(originPos).inflate(16.0D));
			for (CharredPigeonEntity charred : charredList) {
				if (!charred.isBaby() && !charred.isInCourierMission()) {
					charred.startPickupMission(originPos, cargoType, foodBoosted, false, directTargetPos, directMail);
					return new CourierInfo(COURIER_CHARRED, 6);
				}
			}
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(level, EntitySpawnReason.EVENT);
			if (charred != null) {
				charred.setPos(originPos.getX() + 0.5D + ox, spawnY, originPos.getZ() + 0.5D + oz);
				charred.startPickupMission(originPos, cargoType, foodBoosted, true, directTargetPos, directMail);
				level.addFreshEntity(charred);
				level.playSound(null, originPos, ModSounds.CHARRED_PIGEON_FLY, SoundSource.NEUTRAL, 0.85F, 1.0F);
			}
			return new CourierInfo(COURIER_CHARRED, 6);
		}

		// B. Courier Bat: reuse nearby idle CourierBat OR temporarily enlist nearby vanilla Bat (restored upon return!)
		if (courierKind == COURIER_BAT) {
			List<CourierBatEntity> courierBats = level.getEntitiesOfClass(CourierBatEntity.class, new AABB(originPos).inflate(16.0D));
			for (CourierBatEntity existingBat : courierBats) {
				if (!existingBat.isInCourierMission()) {
					existingBat.startPickupMission(originPos, cargoType, foodBoosted, false, false, directTargetPos, directMail);
					return new CourierInfo(COURIER_BAT, 0);
				}
			}
			List<Bat> wildBats = level.getEntitiesOfClass(Bat.class, new AABB(originPos).inflate(16.0D));
			for (Bat wildBat : wildBats) {
				if (wildBat.isAlive()) {
					CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.CONVERSION);
					if (bat != null) {
						bat.setPos(wildBat.getX(), wildBat.getY(), wildBat.getZ());
						bat.setYRot(wildBat.getYRot());
						if (wildBat.hasCustomName()) {
							bat.setCustomName(wildBat.getCustomName());
						}
						wildBat.discard();
						bat.startPickupMission(originPos, cargoType, foodBoosted, false, true, directTargetPos, directMail);
						level.addFreshEntity(bat);
						return new CourierInfo(COURIER_BAT, 0);
					}
				}
			}
			CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(originPos.getX() + 0.5D + ox * 0.5D, spawnY, originPos.getZ() + 0.5D + oz * 0.5D);
				bat.startPickupMission(originPos, cargoType, foodBoosted, true, false, directTargetPos, directMail);
				level.addFreshEntity(bat);
			}
			return new CourierInfo(COURIER_BAT, 0);
		}

		// B2. Mail Snail: reuse nearby free snail (returns home & reverts to wild snail!)
		if (courierKind == COURIER_SNAIL) {
			List<SnailEntity> snails = level.getEntitiesOfClass(SnailEntity.class, new AABB(originPos).inflate(16.0D));
			for (SnailEntity snail : snails) {
				if (!snail.isBaby() && !snail.isInCourierMission()) {
					snail.startPickupMission(originPos, foodBoosted, false, directTargetPos, directMail);
					return new CourierInfo(COURIER_SNAIL, 0);
				}
			}
			SnailEntity snail = ModEntities.SNAIL.create(level, EntitySpawnReason.EVENT);
			if (snail != null) {
				double sx = originPos.getX() + 0.5D + (level.getRandom().nextBoolean() ? 1.8D : -1.8D);
				double sz = originPos.getZ() + 0.5D + (level.getRandom().nextBoolean() ? 1.8D : -1.8D);
				snail.setPos(sx, originPos.getY(), sz);
				snail.startPickupMission(originPos, foodBoosted, true, directTargetPos, directMail);
				level.addFreshEntity(snail);
			}
			return new CourierInfo(COURIER_SNAIL, 0);
		}

		// C. Pigeon courier:
		// 1. Closest Pigeonhole with a pigeon inside within +/-3 chunks
		int centerCx = originPos.getX() >> 4;
		int centerCz = originPos.getZ() >> 4;
		int chunkRadius = 3;
		PigeonholeBlockEntity bestHole = null;
		double bestDistSq = Double.MAX_VALUE;
		for (int cx = centerCx - chunkRadius; cx <= centerCx + chunkRadius; cx++) {
			for (int cz = centerCz - chunkRadius; cz <= centerCz + chunkRadius; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be instanceof PigeonholeBlockEntity hole && hole.getPigeonCount() > 0) {
						double dSq = hole.getBlockPos().distSqr(originPos);
						if (dSq < bestDistSq) {
							bestDistSq = dSq;
							bestHole = hole;
						}
					}
				}
			}
		}
		if (bestHole != null) {
			int releasedVariant = bestHole.releaseCourier(level, originPos, cargoType, foodBoosted, directTargetPos, directMail);
			if (releasedVariant >= 0) {
				return new CourierInfo(COURIER_PIGEON, releasedVariant);
			}
		}

		// 2. Check any free nearby regular pigeon within 16 blocks (returns home & stays normal!)
		List<PigeonEntity> pigeons = level.getEntitiesOfClass(PigeonEntity.class, new AABB(originPos).inflate(16.0D));
		for (PigeonEntity pigeon : pigeons) {
			if (!(pigeon instanceof CharredPigeonEntity) && !pigeon.isBaby() && !pigeon.isInCourierMission()) {
				int v = pigeon.getVariant();
				pigeon.startPickupMission(originPos, cargoType, foodBoosted, false, directTargetPos, directMail);
				return new CourierInfo(COURIER_PIGEON, v);
			}
		}

		// 3. Summon a temporary courier pigeon from the sky (disappears after finishing)
		int variant = level.getRandom().nextInt(6);
		PigeonEntity courier = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (courier != null) {
			courier.setVariant(variant);
			courier.setPos(originPos.getX() + 0.5D + ox, spawnY, originPos.getZ() + 0.5D + oz);
			courier.startPickupMission(originPos, cargoType, foodBoosted, true, directTargetPos, directMail);
			level.addFreshEntity(courier);
			level.playSound(null, originPos, ModSounds.PIGEON_FLY, SoundSource.NEUTRAL, 0.85F, 1.0F);
		}
		return new CourierInfo(COURIER_PIGEON, variant);
	}

	private static boolean summonDeliveryCourier(
		final ServerLevel level,
		final BlockPos targetPos,
		final ItemStack mailStack,
		final CourierInfo courierInfo
	) {
		int cargoType = MailData.isPackage(mailStack) ? PigeonEntity.CARGO_PACKAGE : PigeonEntity.CARGO_LETTER;
		double ox = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double oz = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double spawnY = findClearAirY(level, targetPos, courierInfo.kind() == COURIER_BAT ? 3.5D : 6.5D);

		if (courierInfo.kind() == COURIER_CHARRED) {
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(level, EntitySpawnReason.EVENT);
			if (charred != null) {
				charred.setPos(targetPos.getX() + 0.5D + ox, spawnY, targetPos.getZ() + 0.5D + oz);
				charred.startDeliveryMission(targetPos, mailStack, cargoType);
				level.addFreshEntity(charred);
				return true;
			}
			return false;
		}
		if (courierInfo.kind() == COURIER_BAT) {
			CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(targetPos.getX() + 0.5D + ox * 0.5D, spawnY, targetPos.getZ() + 0.5D + oz * 0.5D);
				bat.startDeliveryMission(targetPos, mailStack, cargoType);
				level.addFreshEntity(bat);
				return true;
			}
			return false;
		}
		if (courierInfo.kind() == COURIER_SNAIL) {
			SnailEntity snail = ModEntities.SNAIL.create(level, EntitySpawnReason.EVENT);
			if (snail != null) {
				double sx = targetPos.getX() + 0.5D + (level.getRandom().nextBoolean() ? 2.4D : -2.4D);
				double sz = targetPos.getZ() + 0.5D + (level.getRandom().nextBoolean() ? 2.4D : -2.4D);
				snail.setPos(sx, targetPos.getY(), sz);
				snail.startDeliveryMission(targetPos, mailStack);
				level.addFreshEntity(snail);
				return true;
			}
			return false;
		}
		PigeonEntity courier = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (courier != null) {
			courier.setVariant(courierInfo.variant());
			courier.setPos(targetPos.getX() + 0.5D + ox, spawnY, targetPos.getZ() + 0.5D + oz);
			courier.startDeliveryMission(targetPos, mailStack, cargoType);
			level.addFreshEntity(courier);
			return true;
		}
		return false;
	}

	private static double findClearAirY(final ServerLevel level, final BlockPos pos, final double desiredOffset) {
		int maxStep = Math.max(2, (int) Math.ceil(desiredOffset));
		int clearUp = 1;
		for (int dy = 1; dy <= maxStep; dy++) {
			if (level.getBlockState(pos.above(dy)).isAir()) {
				clearUp = dy;
			} else {
				break;
			}
		}
		return pos.getY() + Math.max(1.5D, clearUp + 0.2D);
	}

	public static void flushForMailbox(final MailboxBlockEntity mailbox) {
		String norm = normalize(mailbox.getAddress());
		if (norm.isEmpty() || PENDING.isEmpty()) {
			return;
		}
		Iterator<PendingDelivery> it = PENDING.iterator();
		while (it.hasNext()) {
			PendingDelivery d = it.next();
			if (d.normalizedAddress.equals(norm) && serverTickCounter >= d.deliverTick) {
				if (mailbox.receiveMail(d.mail)) {
					it.remove();
				}
			}
		}
	}

	private static void onServerTick(final MinecraftServer server) {
		serverTickCounter++;
		if (PENDING.isEmpty() || (serverTickCounter % 10L) != 0L) {
			return;
		}
		Iterator<PendingDelivery> it = PENDING.iterator();
		while (it.hasNext()) {
			PendingDelivery delivery = it.next();
			if (serverTickCounter < delivery.deliverTick) {
				continue;
			}
			MailboxRecord rec = MAILBOXES.get(delivery.normalizedAddress);
			if (rec == null) {
				continue;
			}
			ServerLevel targetLevel = server.getLevel(rec.dimension());
			if (targetLevel == null || !targetLevel.isLoaded(rec.pos())) {
				continue;
			}
			BlockEntity be = targetLevel.getBlockEntity(rec.pos());
			if (be instanceof MailboxBlockEntity mailbox) {
				if (isMailboxBarricaded(targetLevel, rec.pos())) {
					if (mailbox.receiveMail(delivery.mail)) {
						it.remove();
					}
				} else if (summonDeliveryCourier(targetLevel, rec.pos(), delivery.mail, delivery.courier)) {
					it.remove();
				} else if (mailbox.receiveMail(delivery.mail)) {
					it.remove();
				}
			}
		}
	}
}
