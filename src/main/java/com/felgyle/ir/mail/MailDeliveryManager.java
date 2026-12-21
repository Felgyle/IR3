package com.felgyle.ir.mail;

import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.entity.CharredPigeonEntity;
import com.felgyle.ir.world.entity.CourierBatEntity;
import com.felgyle.ir.world.entity.PigeonEntity;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Global postal delivery system for Envelope:
 * - Tracks all named mailboxes across all dimensions
 * - Consumes food from Mailbox Sun (day seeds) / Moon (night bat food) slots to boost delivery speed 2.5x
 * - ALWAYS dispatches a visible courier (Pigeon daytime Overworld, Courier Bat night/underground, Charred Pigeon in Nether)
 *   to swoop down, pick up the letter/package from the origin mailbox, and swoop down to deliver it at the target mailbox!
 */
public final class MailDeliveryManager {
	public record MailboxRecord(ResourceKey<Level> dimension, BlockPos pos, String displayAddress) {
	}

	private static final class PendingDelivery {
		final String normalizedAddress;
		final ItemStack mail;
		final long deliverTick;

		PendingDelivery(final String normalizedAddress, final ItemStack mail, final long deliverTick) {
			this.normalizedAddress = normalizedAddress;
			this.mail = mail;
			this.deliverTick = deliverTick;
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
		PENDING.add(new PendingDelivery(normalize(targetAddress), mailStack.copy(), serverTickCounter + delayTicks));
	}

	/**
	 * Used when handing mail directly to a live Pigeon via right-click (skip spawning a second pickup courier!).
	 */
	public static boolean dispatchMailDirectFromCourier(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		return dispatchInternal(originLevel, originPos, mailStack, false);
	}

	/**
	 * Dispatches mail from a Mailbox: consumes optional Sun/Moon courier food for 2.5x speed,
	 * summons a visible swoop-down courier to pick up the letter/package, and queues arrival delivery!
	 */
	public static boolean dispatchMail(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		return dispatchInternal(originLevel, originPos, mailStack, true);
	}

	private static boolean dispatchInternal(
		final ServerLevel originLevel,
		final BlockPos originPos,
		final ItemStack mailStack,
		final boolean spawnPickupCourier
	) {
		String address = MailData.getAddress(mailStack);
		if (address.isEmpty()) {
			return false;
		}

		boolean isNether = originLevel.dimension().equals(Level.NETHER);
		boolean isNightOrUnderground = !isNether && (!originLevel.canSeeSky(originPos.above()) || originLevel.isDarkOutside());
		boolean foodBoosted = consumeMailboxFood(originLevel, originPos, isNether, isNightOrUnderground);
		long flightDelay = foodBoosted ? 45L : 100L;
		int cargoType = MailData.isPackage(mailStack) ? PigeonEntity.CARGO_PACKAGE : PigeonEntity.CARGO_LETTER;

		// 1. Built-in Envelope Service Addresses
		if (PostalServiceHandler.isServiceAddress(address)) {
			String returnAddr = MailData.getSender(mailStack);
			if (returnAddr.isEmpty() && originLevel.getBlockEntity(originPos) instanceof MailboxBlockEntity originBox) {
				returnAddr = originBox.getAddress();
			}
			if (findMailbox(returnAddr) == null && !MAILBOXES.isEmpty()) {
				returnAddr = MAILBOXES.values().iterator().next().displayAddress();
			}
			if (spawnPickupCourier) {
				summonPickupCourier(originLevel, originPos, cargoType, isNether, isNightOrUnderground, foodBoosted);
			}
			List<ItemStack> responses = PostalServiceHandler.processServiceMail(originLevel, address, mailStack, returnAddr);
			for (ItemStack resp : responses) {
				queueDirectDelivery(returnAddr, resp, flightDelay + 35L);
			}
			return true;
		}

		// 2. Player Mailbox-to-Mailbox delivery
		MailboxRecord target = findMailbox(address);
		if (target == null) {
			return false;
		}
		if (spawnPickupCourier) {
			summonPickupCourier(originLevel, originPos, cargoType, isNether, isNightOrUnderground, foodBoosted);
		}
		PENDING.add(new PendingDelivery(normalize(address), mailStack.copy(), serverTickCounter + flightDelay));
		return true;
	}

	private static boolean consumeMailboxFood(
		final ServerLevel level,
		final BlockPos pos,
		final boolean isNether,
		final boolean isNightOrUnderground
	) {
		if (!(level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox)) {
			return false;
		}
		int preferredSlot = isNightOrUnderground ? MailboxBlockEntity.NIGHT_FOOD_SLOT : MailboxBlockEntity.DAY_FOOD_SLOT;
		ItemStack food = mailbox.getItem(preferredSlot);
		if (food.isEmpty() && isNether) {
			preferredSlot = MailboxBlockEntity.NIGHT_FOOD_SLOT;
			food = mailbox.getItem(preferredSlot);
		}
		if (!food.isEmpty()) {
			food.shrink(1);
			mailbox.setChanged();
			return true;
		}
		return false;
	}

	private static void summonPickupCourier(
		final ServerLevel level,
		final BlockPos originPos,
		final int cargoType,
		final boolean isNether,
		final boolean isNightOrUnderground,
		final boolean foodBoosted
	) {
		double ox = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double oz = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double spawnY = findClearAirY(level, originPos, isNightOrUnderground ? 3.5D : 6.0D);

		// A. Nether -> Charred Pigeon courier!
		if (isNether) {
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(level, EntitySpawnReason.EVENT);
			if (charred != null) {
				charred.setPos(originPos.getX() + 0.5D + ox, spawnY, originPos.getZ() + 0.5D + oz);
				charred.startPickupMission(originPos, cargoType, foodBoosted, true);
				level.addFreshEntity(charred);
				level.playSound(null, originPos, ModSounds.CHARRED_PIGEON_FLY, SoundSource.NEUTRAL, 0.85F, 1.0F);
			}
			return;
		}

		// B. Night or Underground -> Night Courier Bat!
		if (isNightOrUnderground) {
			CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(originPos.getX() + 0.5D + ox * 0.5D, spawnY, originPos.getZ() + 0.5D + oz * 0.5D);
				bat.startPickupMission(originPos, cargoType, foodBoosted);
				level.addFreshEntity(bat);
			}
			return;
		}

		// C. Daytime Overworld:
		// 1. Search all loaded chunks within +/-3 chunks (~48 blocks) for the closest Pigeonhole with a pigeon inside!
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
		if (bestHole != null && bestHole.releaseCourier(level, originPos, cargoType, foodBoosted)) {
			return;
		}

		// 2. Check any free nearby pigeon within 12 blocks
		List<PigeonEntity> pigeons = level.getEntitiesOfClass(PigeonEntity.class, new AABB(originPos).inflate(12.0D));
		for (PigeonEntity pigeon : pigeons) {
			if (!pigeon.isBaby() && !pigeon.isInCourierMission()) {
				pigeon.startPickupMission(originPos, cargoType, foodBoosted, false);
				return;
			}
		}

		// 3. Always summon an automatic courier pigeon swooping in from the sky!
		PigeonEntity courier = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (courier != null) {
			courier.setVariant(level.getRandom().nextInt(6));
			courier.setPos(originPos.getX() + 0.5D + ox, spawnY, originPos.getZ() + 0.5D + oz);
			courier.startPickupMission(originPos, cargoType, foodBoosted, true);
			level.addFreshEntity(courier);
			level.playSound(null, originPos, ModSounds.PIGEON_FLY, SoundSource.NEUTRAL, 0.85F, 1.0F);
		}
	}

	private static boolean summonDeliveryCourier(final ServerLevel level, final BlockPos targetPos, final ItemStack mailStack) {
		boolean isNether = level.dimension().equals(Level.NETHER);
		boolean isNightOrUnderground = !isNether && (!level.canSeeSky(targetPos.above()) || level.isDarkOutside());
		int cargoType = MailData.isPackage(mailStack) ? PigeonEntity.CARGO_PACKAGE : PigeonEntity.CARGO_LETTER;
		double ox = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double oz = (level.getRandom().nextDouble() - 0.5D) * 5.0D;
		double spawnY = findClearAirY(level, targetPos, isNightOrUnderground ? 3.5D : 6.5D);

		if (isNether) {
			CharredPigeonEntity charred = ModEntities.CHARRED_PIGEON.create(level, EntitySpawnReason.EVENT);
			if (charred != null) {
				charred.setPos(targetPos.getX() + 0.5D + ox, spawnY, targetPos.getZ() + 0.5D + oz);
				charred.startDeliveryMission(targetPos, mailStack, cargoType);
				level.addFreshEntity(charred);
				return true;
			}
			return false;
		}
		if (isNightOrUnderground) {
			CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(targetPos.getX() + 0.5D + ox * 0.5D, spawnY, targetPos.getZ() + 0.5D + oz * 0.5D);
				bat.startDeliveryMission(targetPos, mailStack, cargoType);
				level.addFreshEntity(bat);
				return true;
			}
			return false;
		}
		PigeonEntity courier = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (courier != null) {
			courier.setVariant(level.getRandom().nextInt(6));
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
				// Spawn a visible delivery courier swooping down to drop the mail into the target mailbox!
				if (summonDeliveryCourier(targetLevel, rec.pos(), delivery.mail)) {
					it.remove();
				} else if (mailbox.receiveMail(delivery.mail)) {
					it.remove();
				}
			}
		}
	}
}
