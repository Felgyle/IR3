package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.entity.Ic2EnergyMinecartEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * IC2 Classic EU Cart Loaders & Unloaders (LV, MV, HV, EV):
 * - Loader: pulls EU from the grid and charges any {@link Ic2EnergyMinecartEntity} within 1.5 blocks.
 * - Unloader: extracts EU from any {@link Ic2EnergyMinecartEntity} within 1.5 blocks and pushes it into the EU grid!
 */
public class Ic2CartEnergyStationBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	private final EuTier tier;
	private final boolean unloader;

	public Ic2CartEnergyStationBlock(final EuTier tier, final boolean unloader, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tier = tier;
		this.unloader = unloader;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public EuTier getTier() {
		return this.tier;
	}

	public boolean isUnloader() {
		return this.unloader;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.CART_ENERGY_STATION ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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
		private int storedEu = 0;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.CART_ENERGY_STATION, pos, state);
		}

		private EuTier tier() {
			return this.getBlockState().getBlock() instanceof Ic2CartEnergyStationBlock b ? b.getTier() : EuTier.LV;
		}

		private boolean isUnloader() {
			return this.getBlockState().getBlock() instanceof Ic2CartEnergyStationBlock b && b.isUnloader();
		}

		private int maxEu() {
			return this.tier().maxPacket() * 200;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel sl)) return;
			EuTier t = be.tier();
			int rate = t.maxPacket();
			AABB box = new AABB(pos).inflate(1.4D);
			if (be.isUnloader()) {
				// Drain EU from nearby carts into internal buffer, then emit to grid
				if (be.storedEu < be.maxEu()) {
					for (Ic2EnergyMinecartEntity cart : sl.getEntitiesOfClass(Ic2EnergyMinecartEntity.class, box)) {
						int pulled = cart.extractEu(Math.min(rate, be.maxEu() - be.storedEu));
						if (pulled > 0) {
							be.storedEu += pulled;
							be.setChanged();
							break;
						}
					}
				}
				if (be.storedEu > 0) {
					int sent = EuEnergyNet.emitEu(sl, pos, be, rate, be.storedEu);
					if (sent > 0) {
						be.storedEu -= sent;
						be.setChanged();
					}
				}
			} else {
				// Push EU from internal buffer into nearby carts
				if (be.storedEu > 0) {
					for (Ic2EnergyMinecartEntity cart : sl.getEntitiesOfClass(Ic2EnergyMinecartEntity.class, box)) {
						int added = cart.addEu(Math.min(rate, be.storedEu));
						if (added > 0) {
							be.storedEu -= added;
							be.setChanged();
							break;
						}
					}
				}
			}
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return !this.isUnloader();
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return this.isUnloader();
		}

		@Override
		public int getMaxInputPacket() {
			return this.tier().maxPacket();
		}

		@Override
		public int getSourcePacketSize() {
			return this.tier().maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.isUnloader() ? this.storedEu : 0;
		}

		@Override
		public int getDemandedEu() {
			return this.isUnloader() ? 0 : Math.max(0, this.maxEu() - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			if (this.isUnloader()) return 0;
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			EuTier t = this.tier();
			return Component.literal(String.format(
				"EU %s (%s) | %,d / %,d EU",
				this.isUnloader() ? "Unloader" : "Loader", t.shortName(), this.storedEu, this.maxEu()
			)).withStyle(t.color());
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
}
