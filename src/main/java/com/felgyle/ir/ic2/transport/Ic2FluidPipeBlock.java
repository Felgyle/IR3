package com.felgyle.ir.ic2.transport;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.energy2.Ic2PersonalTankBlock;
import com.felgyle.ir.ic2.energy2.Ic2SteamReactorBlock;
import com.felgyle.ir.ic2.energy2.Ic2SteamTurbineBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 6-way connecting IC2 Classic Fluid Pipe & Pump block (Small, High Volume, Pressure, Detector,
 * Splitter, Void, Simple Pump, Electric Pump) transferring Water, Lava, Steam, Fuel, Biofuel, Wood Gas, and Plasma!
 */
public class Ic2FluidPipeBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

	private static final VoxelShape CORE = Block.box(4.0, 4.0, 4.0, 12.0, 12.0, 12.0);
	private static final VoxelShape ARM_N = Block.box(4.5, 4.5, 0, 11.5, 11.5, 4.5);
	private static final VoxelShape ARM_S = Block.box(4.5, 4.5, 11.5, 11.5, 11.5, 16);
	private static final VoxelShape ARM_W = Block.box(0, 4.5, 4.5, 4.5, 11.5, 11.5);
	private static final VoxelShape ARM_E = Block.box(11.5, 4.5, 4.5, 16, 11.5, 11.5);
	private static final VoxelShape ARM_U = Block.box(4.5, 11.5, 4.5, 11.5, 16, 11.5);
	private static final VoxelShape ARM_D = Block.box(4.5, 0, 4.5, 11.5, 4.5, 11.5);

	private final PipeType pipeType;

	public Ic2FluidPipeBlock(final PipeType pipeType, final BlockBehaviour.Properties properties) {
		super(properties);
		this.pipeType = pipeType;
		this.registerDefaultState(this.stateDefinition.any()
			.setValue(NORTH, false).setValue(SOUTH, false)
			.setValue(EAST, false).setValue(WEST, false)
			.setValue(UP, false).setValue(DOWN, false));
	}

	public PipeType getPipeType() {
		return this.pipeType;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
	}

	private boolean connectsTo(final LevelReader level, final BlockPos pos) {
		BlockState st = level.getBlockState(pos);
		if (st.getBlock() instanceof Ic2FluidPipeBlock) return true;
		BlockEntity be = level.getBlockEntity(pos);
		return be instanceof Ic2PersonalTankBlock.Be || be instanceof Ic2SteamReactorBlock.Be || be instanceof Ic2SteamTurbineBlock.Be;
	}

	private BlockState compute(final LevelReader level, final BlockPos pos, final BlockState base) {
		return base
			.setValue(NORTH, connectsTo(level, pos.north()))
			.setValue(SOUTH, connectsTo(level, pos.south()))
			.setValue(EAST, connectsTo(level, pos.east()))
			.setValue(WEST, connectsTo(level, pos.west()))
			.setValue(UP, connectsTo(level, pos.above()))
			.setValue(DOWN, connectsTo(level, pos.below()));
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return compute(context.getLevel(), context.getClickedPos(), this.defaultBlockState());
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess scheduledTickAccess,
		final BlockPos pos, final Direction direction, final BlockPos neighborPos, final BlockState neighborState, final RandomSource random
	) {
		return compute(level, pos, state);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		if (this.pipeType == PipeType.SIMPLE_PUMP || this.pipeType == PipeType.ELECTRIC_PUMP) {
			return Shapes.block();
		}
		VoxelShape shape = CORE;
		if (state.getValue(NORTH)) shape = Shapes.or(shape, ARM_N);
		if (state.getValue(SOUTH)) shape = Shapes.or(shape, ARM_S);
		if (state.getValue(EAST)) shape = Shapes.or(shape, ARM_E);
		if (state.getValue(WEST)) shape = Shapes.or(shape, ARM_W);
		if (state.getValue(UP)) shape = Shapes.or(shape, ARM_U);
		if (state.getValue(DOWN)) shape = Shapes.or(shape, ARM_D);
		return shape;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.FLUID_PIPE ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.sendOverlayMessage(be.getEuReaderReport());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return this.pipeType == PipeType.DETECTOR;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		if (this.pipeType == PipeType.DETECTOR && level.getBlockEntity(pos) instanceof Be be) {
			return be.getAmountMb() > 0 ? 15 : 0;
		}
		return 0;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity implements IEuSink, IEuInspectable {
		private String fluidId = "";
		private int amountMb = 0;
		private int storedEu = 0;
		private boolean lastDetected = false;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.FLUID_PIPE, pos, state);
		}

		public PipeType getPipeType() {
			return this.getBlockState().getBlock() instanceof Ic2FluidPipeBlock b ? b.getPipeType() : PipeType.SMALL;
		}

		public String getFluidId() {
			return this.fluidId;
		}

		public int getAmountMb() {
			return this.amountMb;
		}

		public int insertFluid(final String id, final int mb) {
			if (mb <= 0 || id.isEmpty()) return 0;
			PipeType pt = this.getPipeType();
			if (pt == PipeType.VOID) {
				return mb; // Instantly destroys excess fluid!
			}
			if (!this.fluidId.isEmpty() && !this.fluidId.equals(id)) return 0;
			int add = Math.min(pt.capacityMb() - this.amountMb, mb);
			if (add > 0) {
				this.fluidId = id;
				this.amountMb += add;
				this.setChanged();
			}
			return add;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			PipeType pt = be.getPipeType();
			if (pt == PipeType.VOID && be.amountMb > 0) {
				be.amountMb = 0;
				be.fluidId = "";
				be.setChanged();
				return;
			}
			// Splitter Pipe shuts off flow when redstone-powered
			if (pt == PipeType.SPLITTER && serverLevel.hasNeighborSignal(pos)) {
				return;
			}

			// Pumps extract from world fluid / adjacent Personal Tank / Steam Reactor
			if (pt == PipeType.SIMPLE_PUMP || pt == PipeType.ELECTRIC_PUMP) {
				boolean canPump = pt == PipeType.SIMPLE_PUMP || be.storedEu >= 8;
				if (canPump && be.amountMb < pt.capacityMb()) {
					int rate = pt.transferRate();
					if (pt == PipeType.ELECTRIC_PUMP) be.storedEu -= 8;
					boolean pulled = false;
					for (Direction d : Direction.values()) {
						BlockPos np = pos.relative(d);
						BlockEntity nbe = serverLevel.getBlockEntity(np);
						if (nbe instanceof Ic2PersonalTankBlock.Be tank && tank.getAmountMb() > 0) {
							if (be.fluidId.isEmpty() || be.fluidId.equals(tank.getFluidId())) {
								int take = tank.extractFluid(Math.min(rate, pt.capacityMb() - be.amountMb));
								if (take > 0) {
									be.insertFluid(tank.getFluidId().isEmpty() ? be.fluidId : tank.getFluidId(), take);
									pulled = true;
									break;
								}
							}
						} else if (nbe instanceof Ic2SteamReactorBlock.Be sr && sr.getSteamMb() > 0) {
							if (be.fluidId.isEmpty() || be.fluidId.equals("steam")) {
								int take = sr.extractSteam(Math.min(rate, pt.capacityMb() - be.amountMb));
								if (take > 0) {
									be.insertFluid("steam", take);
									pulled = true;
									break;
								}
							}
						}
					}
					if (!pulled && serverLevel.getFluidState(pos.below()).is(Fluids.WATER)) {
						be.insertFluid("water", Math.min(rate, pt.capacityMb() - be.amountMb));
					} else if (!pulled && serverLevel.getFluidState(pos.below()).is(Fluids.LAVA)) {
						be.insertFluid("lava", Math.min(rate, pt.capacityMb() - be.amountMb));
					}
				}
			}

			// Push & equalize fluids with adjacent pipes, Personal Tanks, and Steam Turbines!
			if (be.amountMb > 0 && !be.fluidId.isEmpty()) {
				int rate = pt.transferRate();
				for (Direction d : Direction.values()) {
					if (be.amountMb <= 0) break;
					BlockEntity nbe = serverLevel.getBlockEntity(pos.relative(d));
					if (nbe instanceof Ic2PersonalTankBlock.Be tank && pt != PipeType.SIMPLE_PUMP && pt != PipeType.ELECTRIC_PUMP) {
						int sent = tank.insertFluid(be.fluidId, Math.min(be.amountMb, rate));
						if (sent > 0) {
							be.amountMb -= sent;
							if (be.amountMb == 0) be.fluidId = "";
							be.setChanged();
						}
					} else if (nbe instanceof Ic2SteamTurbineBlock.Be turbine && "steam".equals(be.fluidId)) {
						int sent = turbine.injectSteam(Math.min(be.amountMb, rate));
						if (sent > 0) {
							be.amountMb -= sent;
							if (be.amountMb == 0) be.fluidId = "";
							be.setChanged();
						}
					} else if (nbe instanceof Be otherPipe) {
						if (otherPipe.getPipeType() == PipeType.VOID) {
							int sent = Math.min(be.amountMb, rate);
							be.amountMb -= sent;
							if (be.amountMb == 0) be.fluidId = "";
							be.setChanged();
						} else if ((otherPipe.fluidId.isEmpty() || otherPipe.fluidId.equals(be.fluidId)) && be.amountMb > otherPipe.amountMb + 1) {
							int diff = (be.amountMb - otherPipe.amountMb) / 2;
							int toSend = Math.min(Math.max(1, diff), rate);
							int sent = otherPipe.insertFluid(be.fluidId, toSend);
							if (sent > 0) {
								be.amountMb -= sent;
								if (be.amountMb == 0) be.fluidId = "";
								be.setChanged();
							}
						}
					}
				}
			}

			if (pt == PipeType.DETECTOR) {
				boolean detected = be.amountMb > 0;
				if (detected != be.lastDetected) {
					be.lastDetected = detected;
					serverLevel.updateNeighborsAt(pos, state.getBlock());
				}
			}
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return this.getPipeType() == PipeType.ELECTRIC_PUMP;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return this.getPipeType() == PipeType.ELECTRIC_PUMP;
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.MV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return this.getPipeType() == PipeType.ELECTRIC_PUMP ? Math.max(0, 16_000 - this.storedEu) : 0;
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			if (this.getPipeType() != PipeType.ELECTRIC_PUMP) return 0;
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			PipeType pt = this.getPipeType();
			String fl = this.fluidId.isEmpty() ? "Empty" : this.fluidId;
			return Component.literal(String.format(
				"%s | %s: %,d / %,d mB (%d mB/t)",
				pt.id(), fl, this.amountMb, pt.capacityMb(), pt.transferRate()
			)).withStyle(ChatFormatting.AQUA);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.fluidId = input.getStringOr("FluidId", "");
			this.amountMb = input.getIntOr("AmountMb", 0);
			this.storedEu = input.getIntOr("StoredEu", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putString("FluidId", this.fluidId);
			output.putInt("AmountMb", this.amountMb);
			output.putInt("StoredEu", this.storedEu);
		}
	}
}
