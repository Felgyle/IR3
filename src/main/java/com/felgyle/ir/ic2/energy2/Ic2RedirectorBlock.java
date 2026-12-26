package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * IC2 Classic Energy Redirector Master & Slave:
 * link a Redirector Master to any Redirector Slave (via Frequency Transmitter or adjacent placement)
 * to route EU seamlessly across channels (up to EV 2,048 EU/t) with Redstone gating!
 */
public class Ic2RedirectorBlock extends Block implements EntityBlock, IWrenchable {
	private final boolean master;

	public Ic2RedirectorBlock(final boolean master, final BlockBehaviour.Properties properties) {
		super(properties);
		this.master = master;
	}

	public boolean isMaster() {
		return this.master;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.REDIRECTOR ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.sendOverlayMessage(be.getEuReaderReport());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity implements IEuSink, IEuSource, IEuInspectable {
		private static final int MAX_EU = 200_000;
		private int storedEu = 0;
		private @Nullable BlockPos linkedTarget = null;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.REDIRECTOR, pos, state);
		}

		public boolean isMaster() {
			return this.getBlockState().getBlock() instanceof Ic2RedirectorBlock b && b.isMaster();
		}

		public void setLinkedTarget(final @Nullable BlockPos target) {
			this.linkedTarget = target == null ? null : target.immutable();
			this.setChanged();
		}

		public @Nullable BlockPos getLinkedTarget() {
			return this.linkedTarget;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel sl) || be.storedEu <= 0 || sl.hasNeighborSignal(pos)) return;
			if (be.isMaster()) {
				// Forward EU to linked Slave (or adjacent Slaves)
				if (be.linkedTarget != null && sl.isLoaded(be.linkedTarget) && sl.getBlockEntity(be.linkedTarget) instanceof Be slave && !slave.isMaster()) {
					int move = Math.min(be.storedEu, Math.min(EuTier.EV.maxPacket(), MAX_EU - slave.storedEu));
					if (move > 0) {
						be.storedEu -= move;
						slave.storedEu += move;
						be.setChanged();
						slave.setChanged();
						return;
					}
				}
				for (Direction d : Direction.values()) {
					if (sl.getBlockEntity(pos.relative(d)) instanceof Be slave && !slave.isMaster()) {
						int move = Math.min(be.storedEu, Math.min(EuTier.EV.maxPacket(), MAX_EU - slave.storedEu));
						if (move > 0) {
							be.storedEu -= move;
							slave.storedEu += move;
							be.setChanged();
							slave.setChanged();
						}
					}
				}
			} else {
				int sent = EuEnergyNet.emitEu(sl, pos, be, EuTier.EV.maxPacket(), be.storedEu);
				if (sent > 0) {
					be.storedEu -= sent;
					be.setChanged();
				}
			}
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return this.isMaster();
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return !this.isMaster();
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.EV.maxPacket();
		}

		@Override
		public int getSourcePacketSize() {
			return EuTier.EV.maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.isMaster() ? 0 : this.storedEu;
		}

		@Override
		public int getDemandedEu() {
			return this.isMaster() ? Math.max(0, MAX_EU - this.storedEu) : 0;
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			if (!this.isMaster()) return 0;
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			String link = this.linkedTarget != null ? " -> " + this.linkedTarget.toShortString() : "";
			return Component.literal(String.format(
				"Redirector %s | %,d / %,d EU%s",
				this.isMaster() ? "Master" : "Slave", this.storedEu, MAX_EU, link
			)).withStyle(ChatFormatting.AQUA);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.storedEu = input.getIntOr("StoredEu", 0);
			if (input.getIntOr("HasTarget", 0) != 0) {
				this.linkedTarget = new BlockPos(input.getIntOr("TX", 0), input.getIntOr("TY", 0), input.getIntOr("TZ", 0));
			}
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("StoredEu", this.storedEu);
			if (this.linkedTarget != null) {
				output.putInt("HasTarget", 1);
				output.putInt("TX", this.linkedTarget.getX());
				output.putInt("TY", this.linkedTarget.getY());
				output.putInt("TZ", this.linkedTarget.getZ());
			}
		}
	}
}
