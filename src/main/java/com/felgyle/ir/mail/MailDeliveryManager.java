package com.felgyle.ir.mail;

import com.felgyle.ir.mail.block.MailboxBlockEntity;
import com.felgyle.ir.mail.block.PigeonholeBlockEntity;
import com.felgyle.ir.registry.ModSounds;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Tracks all named mailboxes in the active server world and delivers in-transit mail items
 * (including across unloaded chunks via pending delivery queue) with pigeon courier support.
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
			serverTickCounter = 0L;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MAILBOXES.clear();
			PENDING.clear();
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

	/**
	 * Queues a mail item for delivery to the named mailbox after a short courier flight delay.
	 * Returns true if the target mailbox address exists in the world.
	 */
	public static boolean dispatchMail(final ServerLevel originLevel, final BlockPos originPos, final ItemStack mailStack) {
		String address = MailData.getAddress(mailStack);
		MailboxRecord target = findMailbox(address);
		if (target == null) {
			return false;
		}

		// Try to launch a visual courier pigeon from a nearby pigeonhole or nearby tame/wild pigeon!
		launchNearbyCourier(originLevel, originPos);

		// Delivery arrives after 4 seconds (80 ticks) so you can watch the pigeon fly off
		PENDING.add(new PendingDelivery(normalize(address), mailStack.copy(), serverTickCounter + 80L));
		originLevel.playSound(null, originPos, ModSounds.COURIER_MAIL_PICKUP, SoundSource.BLOCKS, 0.9F, 1.0F);
		return true;
	}

	private static void launchNearbyCourier(final ServerLevel level, final BlockPos originPos) {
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

	/**
	 * Immediately flushes any pending deliveries destined for this freshly loaded/opened mailbox.
	 */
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
