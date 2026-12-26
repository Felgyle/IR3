package com.felgyle.ir.ic2.energy2;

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
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * IC2 Classic Flux Generator (LV / MV / HV): converts EU to FE (1 EU = 4 FE) and wirelessly
 * beams induction energy to any nearby IC2 EU sink within a 4-block radius!
 */
public class Ic2FluxGeneratorBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	private final EuTier tier;

	public Ic2FluxGeneratorBlock(final EuTier tier, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tier = tier;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public EuTier getTier() {
		return this.tier;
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
		return level.isClientSide() || type != Ic2BlockEntities.FLUX_GENERATOR ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends BlockEntity implements IEuSink, IEuInspectable {
		private int storedEu = 0;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.FLUX_GENERATOR, pos, state);
		}

		private EuTier tier() {
			return this.getBlockState().getBlock() instanceof Ic2FluxGeneratorBlock b ? b.getTier() : EuTier.LV;
		}

		private int maxEu() {
			return this.tier().maxPacket() * 500;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel sl) || be.storedEu <= 0 || sl.getGameTime() % 4 != 0) return;
			int rate = be.tier().maxPacket();
			for (int dx = -4; dx <= 4 && be.storedEu > 0; dx++) {
				for (int dy = -2; dy <= 2 && be.storedEu > 0; dy++) {
					for (int dz = -4; dz <= 4 && be.storedEu > 0; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) continue;
						BlockPos np = pos.offset(dx, dy, dz);
						BlockEntity nbe = sl.getBlockEntity(np);
						if (nbe instanceof IEuSink sink && !(nbe instanceof Be)) {
							int want = Math.min(be.storedEu, Math.min(rate, sink.getDemandedEu()));
							if (want > 0) {
								int sent = sink.injectEu(Direction.UP, want, Math.min(rate, sink.getMaxInputPacket()));
								if (sent > 0) {
									be.storedEu -= sent;
									be.setChanged();
								}
							}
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
			return true;
		}

		@Override
		public int getMaxInputPacket() {
			return this.tier().maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, this.maxEu() - this.storedEu);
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
			EuTier t = this.tier();
			return Component.literal(String.format(
				"Flux Generator (%s) | %,d / %,d EU (%,d FE)",
				t.shortName(), this.storedEu, this.maxEu(), this.storedEu * 4L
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
