package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Luminator: ultra-efficient electric light block (light 15 for just 1 EU every 4 ticks!).
 */
public class Ic2LuminatorBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);

	public Ic2LuminatorBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2LuminatorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.LUMINATOR) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2LuminatorBlockEntity.serverTick(lvl, p, st, (Ic2LuminatorBlockEntity) be);
	}

	public static class Ic2LuminatorBlockEntity extends BlockEntity implements IEuSink, IEuInspectable {
		public static final int MAX_ENERGY = 1_000;
		private int storedEu = 0;

		public Ic2LuminatorBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.LUMINATOR, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2LuminatorBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean lit = be.storedEu > 0 && !serverLevel.hasNeighborSignal(pos);
			if (lit && (serverLevel.getGameTime() % 4 == 0)) {
				be.storedEu--;
				be.setChanged();
			}
			if (state.getValue(ACTIVE) != lit) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, lit), Block.UPDATE_ALL);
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
			return EuTier.LV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, MAX_ENERGY - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			int accepted = Math.min(getDemandedEu(), amount);
			if (accepted > 0) {
				this.storedEu += accepted;
				this.setChanged();
			}
			return accepted;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format("Luminator | %,d / %,d EU (LV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.LV.color());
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
