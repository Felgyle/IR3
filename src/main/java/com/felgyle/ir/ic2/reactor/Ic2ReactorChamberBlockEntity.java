package com.felgyle.ir.ic2.reactor;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Reactor Chamber BE: acts as an EU output proxy and inspection proxy for its adjacent Nuclear Reactor core.
 */
public class Ic2ReactorChamberBlockEntity extends BlockEntity implements IEuSource, IEuInspectable {
	public Ic2ReactorChamberBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.REACTOR_CHAMBER, pos, state);
	}

	public @Nullable Ic2ReactorBlockEntity findCore() {
		if (this.level == null) {
			return null;
		}
		for (Direction dir : Direction.values()) {
			if (this.level.getBlockEntity(this.worldPosition.relative(dir)) instanceof Ic2ReactorBlockEntity core) {
				return core;
			}
		}
		return null;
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
		Ic2ReactorBlockEntity core = findCore();
		return core != null ? core.getSourcePacketSize() : 0;
	}

	@Override
	public int getAvailableEu() {
		Ic2ReactorBlockEntity core = findCore();
		return core != null ? core.getAvailableEu() : 0;
	}

	@Override
	public Component getEuReaderReport() {
		Ic2ReactorBlockEntity core = findCore();
		return core != null ? core.getEuReaderReport() : Component.literal("Reactor Chamber (unlinked)");
	}
}
