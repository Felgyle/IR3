package com.felgyle.ir.mail;

import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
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
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Tracks all named mailboxes in the active server world, delivers in-transit mail items
 * (including across unloaded chunks and dimensions), launches Pigeon or Night Courier Bat visual couriers,
 * and routes orders addressed to Envelope's built-in Postal Services!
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
	 * Queues a mail item for delivery to a player Mailbox OR processes it through Envelope's Postal Services
	 * (Mail Service, Automated Supply Service, Cloud Depository, Equine Assurance Bureau)!
	 */
	public static boolean dispatchMail(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		String address = MailData.getAddress(mailStack);
		if (address.isEmpty()) {
			return false;
		}

		// Check built-in Envelope Service Addresses first!
		if (PostalServiceHandler.isServiceAddress(address)) {
			String returnAddr = MailData.getSender(mailStack);
			if (returnAddr.isEmpty() && originLevel.getBlockEntity(originPos) instanceof MailboxBlockEntity originBox) {
				returnAddr = originBox.getAddress();
			}
			// Fallback to any registered mailbox if sender didn't specify one
			if (findMailbox(returnAddr) == null && !MAILBOXES.isEmpty()) {
				returnAddr = MAILBOXES.values().iterator().next().displayAddress();
			}
			launchNearbyCourier(originLevel, originPos);
			originLevel.playSound(null, originPos, ModSounds.COURIER_MAIL_PICKUP, SoundSource.BLOCKS, 0.9F, 1.0F);
			List<ItemStack> responses = PostalServiceHandler.processServiceMail(originLevel, address, mailStack, returnAddr);
			for (ItemStack resp : responses) {
				queueDirectDelivery(returnAddr, resp, 60L);
			}
			return true;
		}

		MailboxRecord target = findMailbox(address);
		if (target == null) {
			return false;
		}

		launchNearbyCourier(originLevel, originPos);
		PENDING.add(new PendingDelivery(normalize(address), mailStack.copy(), serverTickCounter + 80L));
		originLevel.playSound(null, originPos, ModSounds.COURIER_MAIL_PICKUP, SoundSource.BLOCKS, 0.9F, 1.0F);
		return true;
	}

	private static void launchNearbyCourier(final ServerLevel level, final BlockPos originPos) {
		// At night or underground (can't see sky), dispatch a Night Courier Bat!
		boolean isDarkOrUnderground = !level.canSeeSky(originPos.above()) || level.isDarkOutside();
		if (isDarkOrUnderground) {
			CourierBatEntity bat = ModEntities.COURIER_BAT.create(level, EntitySpawnReason.EVENT);
			if (bat != null) {
				bat.setPos(originPos.getX() + 0.5D, originPos.getY() + 1.1D, originPos.getZ() + 0.5D);
				level.addFreshEntity(bat);
				return;
			}
		}

		// 1. Check nearby pigeonholes within 8 blocks
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -8; dx <= 8; dx++) {
			for (int dy = -4; dy <= 4; dy++) {
				for (int dz = -8; dz <= 8; dz++) {
					cursor.set(originPos.getX() + dx, originPos.getY() + dy, originPos.getZ() + dz);
					BlockEntity be = level.getBlockEntity(cursor);
					if (be instanceof PigeonholeBlockEntity hole && hole.releaseCourier(level)) {
						return;
					}
				}
			}
		}
		// 2. Otherwise check any nearby loose pigeon within 12 blocks
		List<PigeonEntity> pigeons = level.getEntitiesOfClass(PigeonEntity.class, new AABB(originPos).inflate(12.0D));
		for (PigeonEntity pigeon : pigeons) {
			if (!pigeon.isDelivering()) {
				pigeon.startCourierFlight();
				return;
			}
		}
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
			if (be instanceof MailboxBlockEntity mailbox && mailbox.receiveMail(delivery.mail)) {
				it.remove();
			}
		}
	}
}
