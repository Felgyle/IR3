package com.felgyle.ir.ic2.transport;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Network routing engine for all 16 IC2 Classic Item Transport Tubes:
 * - Extraction / Filtered Extraction / Pickup (5-block vacuum) / Request <-> Provider
 * - BFS tube graph routing with Insertion priority, Filter routing, Round-Robin balancing,
 *   Stacking batching, Void overflow disposal, wireless Teleport Tube channels (0..15),
 *   Limiter target capping, Speed 4x acceleration, and Redstone pulse detection!
 */
public class Ic2TransportTubeBlockEntity extends BaseContainerBlockEntity {
	private static final int MAX_BFS_NODES = 128;
	private static final Map<ResourceKey<Level>, Map<Integer, Set<BlockPos>>> TELEPORT_CHANNELS = new ConcurrentHashMap<>();

	private NonNullList<ItemStack> filterSlots = NonNullList.withSize(9, ItemStack.EMPTY);
	private int channel = 0; // 0..15 for Teleport Tube
	private int filterMode = 0; // 0 = Whitelist, 1 = Blacklist
	private int roundRobinCursor = 0;
	private int tickCounter = 0;
	private int redstonePulseTicks = 0;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int i) {
			return i == 6 ? Ic2TransportTubeBlockEntity.this.filterMode : Ic2TransportTubeBlockEntity.this.channel;
		}

		@Override
		public void set(final int i, final int v) {
			if (i == 6) Ic2TransportTubeBlockEntity.this.filterMode = v & 1;
		}

		@Override
		public int getCount() {
			return Ic2GenericMachineMenu.DATA_COUNT;
		}
	};

	public Ic2TransportTubeBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.TRANSPORT_TUBE, pos, state);
	}

	public TubeType getTubeType() {
		return this.getBlockState().getBlock() instanceof Ic2TransportTubeBlock b ? b.getTubeType() : TubeType.BASE;
	}

	public void cycleChannel() {
		this.unregisterTeleport();
		this.channel = (this.channel + 1) % 16;
		this.registerTeleport();
		this.setChanged();
	}

	public void toggleFilterMode() {
		this.filterMode = 1 - this.filterMode;
		this.setChanged();
	}

	public boolean isEmittingRedstone() {
		return this.redstonePulseTicks > 0;
	}

	public void triggerRedstonePulse(final ServerLevel level) {
		boolean was = this.redstonePulseTicks > 0;
		this.redstonePulseTicks = 10;
		if (!was) {
			level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
		}
	}

	public Component getStatusMessage() {
		TubeType t = this.getTubeType();
		if (t == TubeType.TELEPORT) {
			return Component.literal("Teleport Tube | Channel #" + this.channel).withStyle(ChatFormatting.AQUA);
		}
		if (t.hasFilterGui()) {
			return Component.literal(t.id() + " | " + (this.filterMode == 0 ? "Whitelist" : "Blacklist")).withStyle(ChatFormatting.YELLOW);
		}
		return Component.literal("Transport Tube: " + t.id()).withStyle(ChatFormatting.GRAY);
	}

	private void registerTeleport() {
		if (this.level != null && !this.level.isClientSide() && this.getTubeType() == TubeType.TELEPORT) {
			TELEPORT_CHANNELS
				.computeIfAbsent(this.level.dimension(), k -> new ConcurrentHashMap<>())
				.computeIfAbsent(this.channel, k -> ConcurrentHashMap.newKeySet())
				.add(this.worldPosition.immutable());
		}
	}

	private void unregisterTeleport() {
		if (this.level != null && !this.level.isClientSide()) {
			var byChan = TELEPORT_CHANNELS.get(this.level.dimension());
			if (byChan != null) {
				var set = byChan.get(this.channel);
				if (set != null) set.remove(this.worldPosition);
			}
		}
	}

	@Override
	public void setRemoved() {
		this.unregisterTeleport();
		super.setRemoved();
	}

	public static void clearAllChannels() {
		TELEPORT_CHANNELS.clear();
	}

	public boolean matchesFilter(final ItemStack stack) {
		boolean anyFilter = false;
		boolean matched = false;
		for (ItemStack f : this.filterSlots) {
			if (!f.isEmpty()) {
				anyFilter = true;
				if (f.is(stack.getItem())) {
					matched = true;
					break;
				}
			}
		}
		if (!anyFilter) {
			return true;
		}
		return this.filterMode == 0 ? matched : !matched;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TransportTubeBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		TubeType type = be.getTubeType();
		if (type == TubeType.TELEPORT) {
			be.registerTeleport();
		}
		if (be.redstonePulseTicks > 0) {
			be.redstonePulseTicks--;
			if (be.redstonePulseTicks == 0) {
				serverLevel.updateNeighborsAt(pos, state.getBlock());
			}
		}

		be.tickCounter++;
		int interval = hasAdjacentSpeedTube(serverLevel, pos) ? 3 : 10;
		if (be.tickCounter < interval) {
			return;
		}
		be.tickCounter = 0;

		switch (type) {
			case EXTRACTION, FILTERED_EXTRACTION -> be.doExtract(serverLevel, pos, type == TubeType.FILTERED_EXTRACTION);
			case PICKUP -> be.doPickup(serverLevel, pos);
			case REQUEST -> be.doRequest(serverLevel, pos);
			default -> {
			}
		}
	}

	private static boolean hasAdjacentSpeedTube(final ServerLevel level, final BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (level.getBlockState(pos.relative(d)).getBlock() instanceof Ic2TransportTubeBlock b && b.getTubeType() == TubeType.SPEED) {
				return true;
			}
		}
		return false;
	}

	private void doExtract(final ServerLevel level, final BlockPos pos, final boolean filtered) {
		int maxTransfer = hasAdjacentStackingTube(level, pos) ? 64 : 8;
		for (Direction dir : Direction.values()) {
			BlockPos srcPos = pos.relative(dir);
			BlockEntity srcBe = level.getBlockEntity(srcPos);
			if (!(srcBe instanceof Container src) || srcBe instanceof Ic2TransportTubeBlockEntity) {
				continue;
			}
			for (int slot = 0; slot < src.getContainerSize(); slot++) {
				ItemStack stack = src.getItem(slot);
				if (stack.isEmpty()) continue;
				if (filtered && !this.matchesFilter(stack)) continue;
				if (src instanceof WorldlyContainer wc && !wc.canTakeItemThroughFace(slot, stack, dir.getOpposite())) {
					continue;
				}
				ItemStack packet = stack.copyWithCount(Math.min(stack.getCount(), maxTransfer));
				int moved = routeFromTube(level, pos, srcPos, packet);
				if (moved > 0) {
					stack.shrink(moved);
					if (stack.isEmpty()) src.setItem(slot, ItemStack.EMPTY);
					src.setChanged();
					return;
				}
			}
		}
	}

	private static boolean hasAdjacentStackingTube(final ServerLevel level, final BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (level.getBlockState(pos.relative(d)).getBlock() instanceof Ic2TransportTubeBlock b && b.getTubeType() == TubeType.STACKING) {
				return true;
			}
		}
		return false;
	}

	private void doPickup(final ServerLevel level, final BlockPos pos) {
		AABB box = new AABB(pos).inflate(5.0D);
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && !e.getItem().isEmpty())) {
			ItemStack stack = entity.getItem().copy();
			int moved = routeFromTube(level, pos, null, stack);
			if (moved > 0) {
				entity.getItem().shrink(moved);
				if (entity.getItem().isEmpty()) {
					entity.discard();
				}
				return;
			}
		}
	}

	private void doRequest(final ServerLevel level, final BlockPos pos) {
		// Find adjacent target inventory to fill
		Container dest = null;
		BlockPos destPos = null;
		for (Direction d : Direction.values()) {
			BlockPos np = pos.relative(d);
			BlockEntity nbe = level.getBlockEntity(np);
			if (nbe instanceof Container c && !(nbe instanceof Ic2TransportTubeBlockEntity)) {
				dest = c;
				destPos = np;
				break;
			}
		}
		if (dest == null) return;

		// BFS across tube network for any Provider Tube with a matching item!
		List<BlockPos> network = collectNetwork(level, pos);
		for (BlockPos tubePos : network) {
			if (tubePos.equals(pos)) continue;
			if (!(level.getBlockEntity(tubePos) instanceof Ic2TransportTubeBlockEntity tube) || tube.getTubeType() != TubeType.PROVIDER) {
				continue;
			}
			for (Direction d : Direction.values()) {
				BlockPos provInvPos = tubePos.relative(d);
				if (provInvPos.equals(destPos)) continue;
				BlockEntity pbe = level.getBlockEntity(provInvPos);
				if (!(pbe instanceof Container src) || pbe instanceof Ic2TransportTubeBlockEntity) continue;
				for (int slot = 0; slot < src.getContainerSize(); slot++) {
					ItemStack st = src.getItem(slot);
					if (st.isEmpty() || !this.matchesFilter(st)) continue;
					ItemStack toMove = st.copyWithCount(Math.min(st.getCount(), 8));
					int before = toMove.getCount();
					if (Ic2MachineBlockEntity.insertIntoContainer(dest, toMove)) {
						int moved = before - toMove.getCount();
						st.shrink(moved);
						if (st.isEmpty()) src.setItem(slot, ItemStack.EMPTY);
						src.setChanged();
						notifyRedstoneTubes(level, network);
						return;
					}
				}
			}
		}
	}

	private List<BlockPos> collectNetwork(final ServerLevel level, final BlockPos start) {
		List<BlockPos> ordered = new ArrayList<>();
		Set<BlockPos> visited = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		visited.add(start);
		queue.add(start);

		while (!queue.isEmpty() && visited.size() < MAX_BFS_NODES) {
			BlockPos cur = queue.poll();
			ordered.add(cur);
			BlockEntity curBe = level.getBlockEntity(cur);
			// Wireless jump through Teleport Tubes on the same channel!
			if (curBe instanceof Ic2TransportTubeBlockEntity tb && tb.getTubeType() == TubeType.TELEPORT) {
				var byChan = TELEPORT_CHANNELS.get(level.dimension());
				if (byChan != null) {
					var peers = byChan.get(tb.channel);
					if (peers != null) {
						for (BlockPos peer : peers) {
							if (!visited.contains(peer) && level.isLoaded(peer) && level.getBlockState(peer).getBlock() instanceof Ic2TransportTubeBlock) {
								visited.add(peer);
								queue.add(peer);
							}
						}
					}
				}
			}
			for (Direction d : Direction.values()) {
				BlockPos next = cur.relative(d);
				if (!visited.contains(next) && level.getBlockState(next).getBlock() instanceof Ic2TransportTubeBlock) {
					visited.add(next);
					queue.add(next);
				}
			}
		}
		return ordered;
	}

	private int routeFromTube(final ServerLevel level, final BlockPos startTube, final BlockPos sourceInvPos, final ItemStack packet) {
		List<BlockPos> tubes = collectNetwork(level, startTube);
		List<Container> highPrio = new ArrayList<>();
		List<Container> normalPrio = new ArrayList<>();
		boolean hasVoid = false;
		boolean hasRoundRobin = false;
		Set<BlockPos> seenInvs = new HashSet<>();
		if (sourceInvPos != null) seenInvs.add(sourceInvPos);

		for (BlockPos tp : tubes) {
			if (!(level.getBlockEntity(tp) instanceof Ic2TransportTubeBlockEntity tb)) continue;
			TubeType tt = tb.getTubeType();
			if (tt == TubeType.VOID) hasVoid = true;
			if (tt == TubeType.ROUND_ROBIN) hasRoundRobin = true;
			if (tt == TubeType.EXTRACTION || tt == TubeType.FILTERED_EXTRACTION || tt == TubeType.PROVIDER) {
				continue;
			}
			if (tt == TubeType.FILTER && !tb.matchesFilter(packet)) {
				continue;
			}
			for (Direction d : Direction.values()) {
				BlockPos invPos = tp.relative(d);
				if (!seenInvs.add(invPos)) continue;
				BlockEntity ibe = level.getBlockEntity(invPos);
				if (!(ibe instanceof Container dest) || ibe instanceof Ic2TransportTubeBlockEntity) continue;
				if (tt == TubeType.LIMITER && countMatching(dest, packet) >= 64) continue;
				if (tt == TubeType.INSERTION || tt == TubeType.FILTER) {
					highPrio.add(dest);
				} else {
					normalPrio.add(dest);
				}
			}
		}

		List<Container> targets = !highPrio.isEmpty() ? highPrio : normalPrio;
		if (hasRoundRobin && targets.size() > 1) {
			int shift = Math.floorMod(this.roundRobinCursor++, targets.size());
			List<Container> rotated = new ArrayList<>(targets.size());
			for (int i = 0; i < targets.size(); i++) {
				rotated.add(targets.get((i + shift) % targets.size()));
			}
			targets = rotated;
		}

		int originalCount = packet.getCount();
		for (Container dest : targets) {
			Ic2MachineBlockEntity.insertIntoContainer(dest, packet);
			if (packet.isEmpty()) break;
		}
		int moved = originalCount - packet.getCount();
		if (moved == 0 && hasVoid) {
			notifyRedstoneTubes(level, tubes);
			return originalCount; // Void Tube disposes excess!
		}
		if (moved > 0) {
			notifyRedstoneTubes(level, tubes);
		}
		return moved;
	}

	private static int countMatching(final Container c, final ItemStack sample) {
		int total = 0;
		for (int i = 0; i < c.getContainerSize(); i++) {
			ItemStack st = c.getItem(i);
			if (st.is(sample.getItem())) total += st.getCount();
		}
		return total;
	}

	private static void notifyRedstoneTubes(final ServerLevel level, final List<BlockPos> tubes) {
		for (BlockPos tp : tubes) {
			if (level.getBlockEntity(tp) instanceof Ic2TransportTubeBlockEntity tb && tb.getTubeType() == TubeType.REDSTONE) {
				tb.triggerRedstonePulse(level);
			}
		}
	}

	@Override
	public int getContainerSize() {
		return 9;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir." + this.getTubeType().id());
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.filterSlots;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.filterSlots = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(final int id, final Inventory inv) {
		return new Ic2GenericMachineMenu(Ic2Menus.TUBE_FILTER, Ic2PanelLayout.TUBE_FILTER, id, inv, this, this.data, (player, btn) -> {
			this.toggleFilterMode();
			player.sendOverlayMessage(this.getStatusMessage());
		});
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.filterSlots = NonNullList.withSize(9, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.filterSlots);
		this.channel = Math.floorMod(input.getIntOr("Channel", 0), 16);
		this.filterMode = input.getIntOr("FilterMode", 0) & 1;
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.filterSlots);
		output.putInt("Channel", this.channel);
		output.putInt("FilterMode", this.filterMode);
	}
}
