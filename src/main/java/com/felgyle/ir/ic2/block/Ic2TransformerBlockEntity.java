package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Block entity for LV / MV / HV Transformers:
 * buffers up to 4x high-voltage packet and steps voltage down (or up when redstone-powered).
 */
public class Ic2TransformerBlockEntity extends BlockEntity implements IEuSource, IEuSink, IEuInspectable {
	private int storedEu = 0;

	public Ic2TransformerBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.TRANSFORMER, pos, state);
	}

	public TransformerType getTransformerType() {
		if (this.getBlockState().getBlock() instanceof Ic2TransformerBlock block) {
			return block.getTransformerType();
		}
		return TransformerType.LV;
	}

	private boolean isStepUp() {
		return this.getBlockState().getValue(Ic2TransformerBlock.POWERED);
	}

	private Direction highVoltageFace() {
		return this.getBlockState().getValue(Ic2TransformerBlock.FACING);
	}

	private int maxBuffer() {
		return this.getTransformerType().highTier().maxPacket() * 4;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TransformerBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (be.storedEu <= 0) {
			return;
		}
		TransformerType type = be.getTransformerType();
		if (be.isStepUp()) {
			int outPacket = type.highTier().maxPacket();
			if (be.storedEu >= outPacket) {
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, outPacket, be.storedEu);
				if (emitted > 0) {
					be.storedEu -= emitted;
					be.setChanged();
				}
			}
		} else {
			// Step down: emit up to 4 packets of lowTier per tick!
			int outPacket = type.lowTier().maxPacket();
			for (int i = 0; i < 4 && be.storedEu > 0; i++) {
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, outPacket, be.storedEu);
				if (emitted <= 0) {
					break;
				}
				be.storedEu -= emitted;
				be.setChanged();
			}
		}
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean emitsEuTo(final Direction side) {
		return this.isStepUp() ? side == this.highVoltageFace() : side != this.highVoltageFace();
	}

	@Override
	public int getSourcePacketSize() {
		TransformerType t = this.getTransformerType();
		return this.isStepUp() ? t.highTier().maxPacket() : t.lowTier().maxPacket();
	}

	@Override
	public int getAvailableEu() {
		return this.storedEu;
	}

	@Override
	public boolean acceptsEuFrom(final Direction side) {
		return this.isStepUp() ? side != this.highVoltageFace() : side == this.highVoltageFace();
	}

	@Override
	public int getMaxInputPacket() {
		TransformerType t = this.getTransformerType();
		return this.isStepUp() ? t.lowTier().maxPacket() : t.highTier().maxPacket();
	}

	@Override
	public int getDemandedEu() {
		return Math.max(0, this.maxBuffer() - this.storedEu);
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		if (!this.acceptsEuFrom(fromSide) || amount <= 0) {
			return 0;
		}
		int accepted = Math.min(this.getDemandedEu(), amount);
		if (accepted > 0) {
			this.storedEu += accepted;
			this.setChanged();
		}
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		TransformerType t = this.getTransformerType();
		String mode = this.isStepUp()
			? t.lowTier().shortName() + " -> " + t.highTier().shortName() + " (Step-Up)"
			: t.highTier().shortName() + " -> " + t.lowTier().shortName() + " (Step-Down)";
		return Component.literal(String.format("%s | %s | Buffer: %,d EU", t.id(), mode, this.storedEu))
			.withStyle(t.highTier().color());
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.storedEu = input.getIntOr("StoredEu", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("StoredEu", this.storedEu);
	}
}
