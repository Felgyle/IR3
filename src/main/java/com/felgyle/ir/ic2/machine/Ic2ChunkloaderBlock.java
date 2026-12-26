package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * MV Chunkloader: keeps a 3x3 chunk area force-loaded via {@link ServerLevel#setChunkForced}
 * while supplied with 32 EU/t. Automatically releases forced chunks when unpowered or removed.
 */
public class Ic2ChunkloaderBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2ChunkloaderBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.CHUNKLOADER ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.sendOverlayMessage(be.getEuReaderReport());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof Be be) {
			be.setForced(sl, false);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof Be be) {
			be.setForced(sl, false);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity implements IEuSink, IEuInspectable {
		public static final int MAX_EU = 32_000;
		private static final int EU_PER_TICK = 32;

		private int storedEu = 0;
		private boolean forcing = false;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.CHUNKLOADER, pos, state);
		}

		public void setForced(final ServerLevel level, final boolean force) {
			if (this.forcing == force) {
				return;
			}
			ChunkPos center = ChunkPos.containing(this.worldPosition);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					level.setChunkForced(center.x() + dx, center.z() + dz, force);
				}
			}
			this.forcing = force;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel) || serverLevel.getServer().isStopped()) {
				return;
			}
			boolean active = be.storedEu >= EU_PER_TICK && !serverLevel.hasNeighborSignal(pos);
			if (active) {
				be.storedEu -= EU_PER_TICK;
				be.setForced(serverLevel, true);
				be.setChanged();
			} else {
				be.setForced(serverLevel, false);
			}
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
		}

		@Override
		public void setRemoved() {
			// Do NOT call ServerLevel#setChunkForced during chunk unload / server shutdown (can deadlock ChunkMap.close()).
			// Forced chunks are released explicitly on block destruction, wrench dismantle, or power loss.
			this.forcing = false;
			super.setRemoved();
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return true;
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.MV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, MAX_EU - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Chunkloader (3x3) | %s | %,d / %,d EU (MV)",
				this.forcing ? "ACTIVE" : "OFF", this.storedEu, MAX_EU
			)).withStyle(this.forcing ? EuTier.LV.color() : EuTier.MV.color());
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
