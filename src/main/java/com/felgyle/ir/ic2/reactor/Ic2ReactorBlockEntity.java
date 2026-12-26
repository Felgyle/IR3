package com.felgyle.ir.ic2.reactor;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.block.Ic2ExplosiveBlock;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.menu.Ic2ReactorMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Authentic IC2 Classic Nuclear Reactor (9x6 grid expandable via 0..6 adjacent Reactor Chambers):
 * - Runs 1 full 2D thermal/neutron cycle every 20 ticks (1s) when powered by Redstone.
 * - Emits up to 2048 EU/t (EV) through the Reactor Core and all adjacent Reactor Chambers.
 * - Simulates Fuel Rods (Single/Dual/Quad), Neutron Reflectors, Coolant Cells, Heat Vents, Exchangers, Plating,
 *   radiation hazards (blocked by Hazmat/Quantum!), and Reactor Meltdown at 100% hull heat!
 */
public class Ic2ReactorBlockEntity extends BaseContainerBlockEntity implements IEuSource, IEuInspectable {
	public static final int ROWS = 6;
	public static final int MAX_COLS = 9;
	public static final int CONTAINER_SIZE = ROWS * MAX_COLS; // 54
	public static final int BASE_MAX_HEAT = 10_000;
	private static final int[][] ORTHO = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int hullHeat = 0;
	private int maxHeat = BASE_MAX_HEAT;
	private int outputEuPerTick = 0;
	private int activeCols = 3;
	private int cycleTicker = 0;
	private int soundTimer = 0;
	private boolean active = false;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> Ic2ReactorBlockEntity.this.hullHeat;
				case 1 -> Ic2ReactorBlockEntity.this.maxHeat;
				case 2 -> Ic2ReactorBlockEntity.this.outputEuPerTick;
				case 3 -> Ic2ReactorBlockEntity.this.activeCols;
				case 4 -> Ic2ReactorBlockEntity.this.active ? 1 : 0;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> Ic2ReactorBlockEntity.this.hullHeat = value;
				case 1 -> Ic2ReactorBlockEntity.this.maxHeat = value;
				case 2 -> Ic2ReactorBlockEntity.this.outputEuPerTick = value;
				case 3 -> Ic2ReactorBlockEntity.this.activeCols = value;
				case 4 -> Ic2ReactorBlockEntity.this.active = value != 0;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return 5;
		}
	};

	public Ic2ReactorBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.NUCLEAR_REACTOR, pos, state);
	}

	public int getHullHeat() {
		return this.hullHeat;
	}

	public int getMaxHeat() {
		return this.maxHeat;
	}

	public int getOutputEuPerTick() {
		return this.outputEuPerTick;
	}

	public int getActiveCols() {
		return this.activeCols;
	}

	public boolean isActive() {
		return this.active;
	}

	public int countAdjacentChambers(final Level level) {
		int chambers = 0;
		for (Direction dir : Direction.values()) {
			if (level.getBlockState(this.worldPosition.relative(dir)).getBlock() instanceof Ic2ReactorChamberBlock) {
				chambers++;
			}
		}
		return Math.min(6, chambers);
	}

	public boolean isRedstoneEnabled(final Level level) {
		if (level.hasNeighborSignal(this.worldPosition)) {
			return true;
		}
		for (Direction dir : Direction.values()) {
			BlockPos adj = this.worldPosition.relative(dir);
			if (level.getBlockState(adj).getBlock() instanceof Ic2ReactorChamberBlock && level.hasNeighborSignal(adj)) {
				return true;
			}
		}
		return false;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2ReactorBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		be.activeCols = 3 + be.countAdjacentChambers(serverLevel);
		boolean powered = be.isRedstoneEnabled(serverLevel);

		be.cycleTicker++;
		if (be.cycleTicker >= 20) {
			be.cycleTicker = 0;
			be.runReactorCycle(serverLevel, pos, powered);
			// Reactor may have melted down & removed itself!
			if (serverLevel.getBlockEntity(pos) != be) {
				return;
			}
		}

		// Emit generated EU every tick into the EnergyNet (from Core + Chambers!)
		if (be.active && be.outputEuPerTick > 0) {
			int remaining = be.outputEuPerTick;
			int packet = Math.min(EuTier.EV.maxPacket(), remaining);
			remaining -= EuEnergyNet.emitEu(serverLevel, pos, be, packet, remaining);
			if (remaining > 0) {
				for (Direction dir : Direction.values()) {
					if (remaining <= 0) {
						break;
					}
					BlockPos chamberPos = pos.relative(dir);
					if (serverLevel.getBlockEntity(chamberPos) instanceof Ic2ReactorChamberBlockEntity chamber) {
						remaining -= EuEnergyNet.emitEu(serverLevel, chamberPos, chamber, Math.min(EuTier.EV.maxPacket(), remaining), remaining);
					}
				}
			}
		}

		if (state.getValue(Ic2ReactorBlock.ACTIVE) != be.active) {
			serverLevel.setBlock(pos, state.setValue(Ic2ReactorBlock.ACTIVE, be.active), Block.UPDATE_ALL);
		}
		if (be.active) {
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.REACTOR_OPERATING, SoundSource.BLOCKS, 0.45F, 1.0F);
				be.soundTimer = 60;
			} else {
				be.soundTimer--;
			}
		} else {
			be.soundTimer = 0;
		}
	}

	/**
	 * Executes one 1-second IC2 Classic thermal & neutron reactor simulation step.
	 */
	public void runReactorCycle(final ServerLevel level, final BlockPos pos, final boolean redstoneOn) {
		int cols = this.activeCols;
		int newMaxHeat = BASE_MAX_HEAT;
		float explosionMult = 1.0F;
		int fuelRodCount = 0;

		// Pass 1: Tally plating modifiers
		for (int r = 0; r < ROWS; r++) {
			for (int c = 0; c < cols; c++) {
				ItemStack stack = this.items.get(r * MAX_COLS + c);
				if (stack.getItem() instanceof ReactorComponentItem comp
					&& comp.getComponentType().category == ReactorComponentItem.ComponentType.Category.PLATING) {
					newMaxHeat += comp.getComponentType().maxHeatBonus;
					explosionMult *= comp.getComponentType().explosionMultiplier;
				}
			}
		}
		this.maxHeat = newMaxHeat;

		int euThisCycle = 0;
		if (redstoneOn) {
			// Pass 2: Simulate Uranium Fuel Cells (pulses, EU output, heat distribution)
			for (int r = 0; r < ROWS; r++) {
				for (int c = 0; c < cols; c++) {
					int idx = r * MAX_COLS + c;
					ItemStack stack = this.items.get(idx);
					if (!(stack.getItem() instanceof ReactorComponentItem comp)
						|| comp.getComponentType().category != ReactorComponentItem.ComponentType.Category.FUEL) {
						continue;
					}
					int rods = comp.getComponentType().rodCount;
					fuelRodCount += rods;
					int baseInternalPulses = rods == 1 ? 1 : (rods == 2 ? 2 : 3);
					int neighborPulses = 0;
					List<ItemStack> heatAcceptors = new ArrayList<>(4);

					for (int[] d : ORTHO) {
						int nr = r + d[0];
						int nc = c + d[1];
						if (nr < 0 || nr >= ROWS || nc < 0 || nc >= cols) {
							continue;
						}
						int nIdx = nr * MAX_COLS + nc;
						ItemStack neighbor = this.items.get(nIdx);
						if (!(neighbor.getItem() instanceof ReactorComponentItem nComp)) {
							continue;
						}
						var nType = nComp.getComponentType();
						if (nType.category == ReactorComponentItem.ComponentType.Category.FUEL) {
							neighborPulses++;
						} else if (nType.category == ReactorComponentItem.ComponentType.Category.REFLECTOR) {
							neighborPulses += nType.reflectPulses;
							if (ReactorComponentItem.consumeCycle(neighbor, rods)) {
								this.items.set(nIdx, ItemStack.EMPTY);
							}
						} else if (nType.storesHeat()) {
							heatAcceptors.add(neighbor);
						}
					}

					int totalPulses = baseInternalPulses + neighborPulses;
					euThisCycle += 5 * rods * totalPulses;
					int generatedHeat = 2 * rods * totalPulses * (totalPulses + 1);

					// Distribute heat evenly across adjacent heat-acceptors; remainder goes to hull!
					if (!heatAcceptors.isEmpty()) {
						int perNeighbor = generatedHeat / heatAcceptors.size();
						int rem = generatedHeat - perNeighbor * heatAcceptors.size();
						for (ItemStack acceptor : heatAcceptors) {
							if (ReactorComponentItem.alterHeat(acceptor, perNeighbor)) {
								removeStack(acceptor);
							}
						}
						this.hullHeat += rem;
					} else {
						this.hullHeat += generatedHeat;
					}

					if (ReactorComponentItem.consumeCycle(stack, 1)) {
						this.items.set(idx, ItemStack.EMPTY);
					}
				}
			}
		}

		// Pass 3: Heat Exchangers (balance between neighbors & reactor hull)
		for (int r = 0; r < ROWS; r++) {
			for (int c = 0; c < cols; c++) {
				int idx = r * MAX_COLS + c;
				ItemStack stack = this.items.get(idx);
				if (!(stack.getItem() instanceof ReactorComponentItem comp)
					|| comp.getComponentType().category != ReactorComponentItem.ComponentType.Category.EXCHANGER) {
					continue;
				}
				var t = comp.getComponentType();
				// Balance with hull
				if (t.hullTransfer > 0 && this.hullHeat > 0) {
					double myRatio = (double) ReactorComponentItem.getStoredHeat(stack) / t.maxValue;
					double hullRatio = (double) this.hullHeat / Math.max(1, this.maxHeat);
					int delta = (int) Math.round((hullRatio - myRatio) * t.hullTransfer);
					delta = Math.max(-t.hullTransfer, Math.min(t.hullTransfer, delta));
					if (delta != 0) {
						if (delta > 0) {
							int move = Math.min(delta, this.hullHeat);
							this.hullHeat -= move;
							if (ReactorComponentItem.alterHeat(stack, move)) {
								this.items.set(idx, ItemStack.EMPTY);
								continue;
							}
						} else {
							int move = Math.min(-delta, ReactorComponentItem.getStoredHeat(stack));
							ReactorComponentItem.alterHeat(stack, -move);
							this.hullHeat += move;
						}
					}
				}
				// Balance with orthogonal neighbors
				for (int[] d : ORTHO) {
					int nr = r + d[0];
					int nc = c + d[1];
					if (nr < 0 || nr >= ROWS || nc < 0 || nc >= cols) {
						continue;
					}
					int nIdx = nr * MAX_COLS + nc;
					ItemStack nb = this.items.get(nIdx);
					if (!(nb.getItem() instanceof ReactorComponentItem nComp) || !nComp.getComponentType().storesHeat()) {
						continue;
					}
					double myRatio = (double) ReactorComponentItem.getStoredHeat(stack) / t.maxValue;
					double nbRatio = (double) ReactorComponentItem.getStoredHeat(nb) / nComp.getComponentType().maxValue;
					int delta = (int) Math.round((nbRatio - myRatio) * t.sideTransfer);
					if (delta > 0) {
						int move = Math.min(delta, ReactorComponentItem.getStoredHeat(nb));
						ReactorComponentItem.alterHeat(nb, -move);
						if (ReactorComponentItem.alterHeat(stack, move)) {
							this.items.set(idx, ItemStack.EMPTY);
							break;
						}
					} else if (delta < 0) {
						int move = Math.min(-delta, ReactorComponentItem.getStoredHeat(stack));
						ReactorComponentItem.alterHeat(stack, -move);
						if (ReactorComponentItem.alterHeat(nb, move)) {
							this.items.set(nIdx, ItemStack.EMPTY);
						}
					}
				}
			}
		}

		// Pass 4: Heat Vents & Component Heat Vents
		for (int r = 0; r < ROWS; r++) {
			for (int c = 0; c < cols; c++) {
				int idx = r * MAX_COLS + c;
				ItemStack stack = this.items.get(idx);
				if (!(stack.getItem() instanceof ReactorComponentItem comp)) {
					continue;
				}
				var t = comp.getComponentType();
				if (t.category == ReactorComponentItem.ComponentType.Category.VENT) {
					if (t.hullTransfer > 0 && this.hullHeat > 0) {
						int pull = Math.min(t.hullTransfer, this.hullHeat);
						this.hullHeat -= pull;
						if (ReactorComponentItem.alterHeat(stack, pull)) {
							this.items.set(idx, ItemStack.EMPTY);
							continue;
						}
					}
					if (t.selfCool > 0) {
						ReactorComponentItem.alterHeat(stack, -t.selfCool);
					}
				} else if (t.category == ReactorComponentItem.ComponentType.Category.COMPONENT_VENT) {
					for (int[] d : ORTHO) {
						int nr = r + d[0];
						int nc = c + d[1];
						if (nr < 0 || nr >= ROWS || nc < 0 || nc >= cols) {
							continue;
						}
						ItemStack nb = this.items.get(nr * MAX_COLS + nc);
						if (nb.getItem() instanceof ReactorComponentItem nComp && nComp.getComponentType().storesHeat()) {
							ReactorComponentItem.alterHeat(nb, -t.sideTransfer);
						}
					}
				}
			}
		}

		// Passive tiny hull cooling when offline
		if (!redstoneOn && this.hullHeat > 0) {
			this.hullHeat = Math.max(0, this.hullHeat - 2);
		}

		this.outputEuPerTick = euThisCycle;
		this.active = redstoneOn && euThisCycle > 0;

		// Pass 5: Heat hazards & Meltdown!
		float heatFrac = (float) this.hullHeat / (float) Math.max(1, this.maxHeat);
		if (heatFrac >= 1.0F) {
			float blastPower = Math.max(10.0F, Math.min(35.0F, (10.0F + fuelRodCount * 2.5F) * explosionMult));
			this.items.clear();
			Ic2ExplosiveBlock.detonate(level, pos, true, blastPower);
			return;
		}
		if (heatFrac >= 0.40F) {
			SoundEvent geiger = heatFrac >= 0.75F ? Ic2Sounds.GEIGER_HIGH : (heatFrac >= 0.55F ? Ic2Sounds.GEIGER_MED : Ic2Sounds.GEIGER_LOW);
			level.playSound(null, pos, geiger, SoundSource.BLOCKS, 0.85F, 1.0F);
			level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 4, 0.35, 0.2, 0.35, 0.02);
		}
		if (heatFrac >= 0.70F) {
			AABB radBox = new AABB(pos).inflate(6.0D);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, radBox, LivingEntity::isAlive)) {
				if (!Ic2ArmorHandler.hasFullHazmat(victim)) {
					victim.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
					if (heatFrac >= 0.85F) {
						victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
					}
				}
			}
		}

		this.setChanged();
	}

	private void removeStack(final ItemStack target) {
		for (int i = 0; i < this.items.size(); i++) {
			if (this.items.get(i) == target) {
				this.items.set(i, ItemStack.EMPTY);
				return;
			}
		}
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean emitsEuTo(final Direction side) {
		return true;
	}

	@Override
	public int getSourcePacketSize() {
		return Math.min(EuTier.EV.maxPacket(), Math.max(1, this.outputEuPerTick));
	}

	@Override
	public int getAvailableEu() {
		return this.active ? this.outputEuPerTick : 0;
	}

	@Override
	public Component getEuReaderReport() {
		int pct = Math.round((this.hullHeat * 100.0F) / Math.max(1, this.maxHeat));
		ChatFormatting color = pct >= 70 ? ChatFormatting.RED : (pct >= 40 ? ChatFormatting.GOLD : ChatFormatting.GREEN);
		return Component.literal(String.format(
			"Nuclear Reactor | +%d EU/t | Heat: %,d / %,d (%d%%) | Cols: %d/9",
			this.outputEuPerTick,
			this.hullHeat,
			this.maxHeat,
			pct,
			this.activeCols
		)).withStyle(color);
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.ir.nuclear_reactor");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory playerInventory) {
		return new Ic2ReactorMenu(containerId, playerInventory, this, this.data);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.hullHeat = input.getIntOr("HullHeat", 0);
		this.maxHeat = input.getIntOr("MaxHeat", BASE_MAX_HEAT);
		this.outputEuPerTick = input.getIntOr("OutputEu", 0);
		this.activeCols = input.getIntOr("ActiveCols", 3);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("HullHeat", this.hullHeat);
		output.putInt("MaxHeat", this.maxHeat);
		output.putInt("OutputEu", this.outputEuPerTick);
		output.putInt("ActiveCols", this.activeCols);
	}
}
