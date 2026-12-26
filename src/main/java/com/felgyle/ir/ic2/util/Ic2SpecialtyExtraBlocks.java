package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.registry.ModBlocks;
import com.felgyle.ir.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Collection of authentic IC2 Classic specialty utility blocks:
 * - {@link CreativeSourceBlock}: Infinite LuV EU Creative Generator (with right-click tier selector!)
 * - {@link SoundBeaconBlock}: Industrial Alarm / Horn triggered by Redstone
 * - {@link AdvancedComparatorBlock}: Programmable redstone threshold comparator
 * - {@link ResinSheetBlock}: Sticky slowing resin floor mat (made from IR³ Hevea Resin!)
 * - {@link TreetapAndBucketBlock}: Automated passive Hevea Sap tapper mounted beside IR³ rubber sap logs!
 * - {@link PlanterPotBlock}: Decorative indoor IC2 Crop planter pot
 * - {@link Ic2CakeBlock}: 4 placeable IC2 Cakes (Chocolate, Coffee, Honey, Lemon) with signature slice buffs!
 */
public final class Ic2SpecialtyExtraBlocks {
	private Ic2SpecialtyExtraBlocks() {
	}

	/** Creative Infinite EU Generator (adjustable LV -> LuV output). */
	public static final class CreativeSourceBlock extends Block implements EntityBlock, IWrenchable {
		public CreativeSourceBlock(final BlockBehaviour.Properties props) {
			super(props);
		}

		@Override
		public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
			return new CreativeSourceBe(pos, state);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
			return level.isClientSide() || type != Ic2BlockEntities.CREATIVE_SOURCE ? null : (lvl, p, st, be) -> CreativeSourceBe.serverTick(lvl, p, st, (CreativeSourceBe) be);
		}

		@Override
		protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
			if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CreativeSourceBe be) {
				be.cycleTier();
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
	}

	public static final class CreativeSourceBe extends BlockEntity implements IEuSource, IEuInspectable {
		private int tierIndex = 6; // Default LuV (32,768 EU/t)

		public CreativeSourceBe(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.CREATIVE_SOURCE, pos, state);
		}

		public EuTier tier() {
			EuTier[] vals = EuTier.values();
			return vals[Math.floorMod(this.tierIndex, vals.length)];
		}

		public void cycleTier() {
			this.tierIndex = (this.tierIndex + 1) % EuTier.values().length;
			this.setChanged();
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final CreativeSourceBe be) {
			if (!(level instanceof ServerLevel sl) || sl.hasNeighborSignal(pos)) return;
			int pkt = be.tier().maxPacket();
			EuEnergyNet.emitEu(sl, pos, be, pkt, pkt);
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
			return this.tier().maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.tier().maxPacket();
		}

		@Override
		public Component getEuReaderReport() {
			EuTier t = this.tier();
			return Component.literal("Creative EU Source | " + t.shortName() + " (" + t.maxPacket() + " EU/t)").withStyle(t.color());
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.tierIndex = input.getIntOr("Tier", 6);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("Tier", this.tierIndex);
		}
	}

	/** Industrial Sound Beacon: emits alarm sound periodically when powered by Redstone (Right-Click cycles pitch/tone). */
	public static final class SoundBeaconBlock extends Block implements EntityBlock, IWrenchable {
		public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

		public SoundBeaconBlock(final BlockBehaviour.Properties props) {
			super(props);
			this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
		}

		@Override
		protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(ACTIVE);
		}

		@Override
		public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
			return new SoundBeaconBe(pos, state);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
			return level.isClientSide() || type != Ic2BlockEntities.SOUND_BEACON ? null : (lvl, p, st, be) -> SoundBeaconBe.serverTick(lvl, p, st, (SoundBeaconBe) be);
		}

		@Override
		protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
			if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SoundBeaconBe be) {
				be.mode = (be.mode + 1) % 3;
				be.setChanged();
				String[] names = {"Klaxon Alarm", "Geiger Alert", "Factory Horn"};
				player.sendOverlayMessage(Component.literal("Sound Beacon: " + names[be.mode]).withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
			return true;
		}
	}

	public static final class SoundBeaconBe extends BlockEntity {
		int mode = 0;

		public SoundBeaconBe(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.SOUND_BEACON, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final SoundBeaconBe be) {
			if (!(level instanceof ServerLevel sl)) return;
			boolean powered = sl.hasNeighborSignal(pos);
			if (state.getValue(SoundBeaconBlock.ACTIVE) != powered) {
				sl.setBlock(pos, state.setValue(SoundBeaconBlock.ACTIVE, powered), Block.UPDATE_ALL);
			}
			if (powered && sl.getGameTime() % 30 == 0) {
				var sound = switch (be.mode) {
					case 1 -> Ic2Sounds.GEIGER_HIGH;
					case 2 -> SoundEvents.NOTE_BLOCK_BELL.value();
					default -> Ic2Sounds.OVERLOAD;
				};
				sl.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, be.mode == 2 ? 0.65F : 1.0F);
			}
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.mode = Math.floorMod(input.getIntOr("Mode", 0), 3);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("Mode", this.mode);
		}
	}

	/** Advanced Comparator: right-click to set redstone threshold (1..15); emits 15 when back signal >= threshold! */
	public static final class AdvancedComparatorBlock extends HorizontalDirectionalBlock implements IWrenchable {
		public static final BooleanProperty POWERED = BooleanProperty.create("powered");
		public static final IntegerProperty THRESHOLD = IntegerProperty.create("threshold", 1, 15);
		private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);

		public AdvancedComparatorBlock(final BlockBehaviour.Properties props) {
			super(props);
			this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(THRESHOLD, 8));
		}

		@Override
		protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING, POWERED, THRESHOLD);
		}

		@Override
		public BlockState getStateForPlacement(final BlockPlaceContext context) {
			return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		}

		@Override
		protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
			if (!level.isClientSide()) {
				int next = (state.getValue(THRESHOLD) % 15) + 1;
				int backSig = level.getSignal(pos.relative(state.getValue(FACING).getOpposite()), state.getValue(FACING).getOpposite());
				boolean on = backSig >= next;
				level.setBlock(pos, state.setValue(THRESHOLD, next).setValue(POWERED, on), Block.UPDATE_ALL);
				level.updateNeighborsAt(pos, this);
				player.sendOverlayMessage(Component.literal("Advanced Comparator Threshold: " + next + "/15").withStyle(ChatFormatting.RED));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected boolean isSignalSource(final BlockState state) {
			return true;
		}

		@Override
		protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
			return state.getValue(POWERED) && direction == state.getValue(FACING).getOpposite() ? 15 : 0;
		}

		@Override
		public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
			return true;
		}
	}

	/** Sticky Resin Sheet: thin amber floor sheet that slows mobs & cushions falls. */
	public static final class ResinSheetBlock extends Block {
		private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

		public ResinSheetBlock(final BlockBehaviour.Properties props) {
			super(props);
		}

		@Override
		protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected void entityInside(final BlockState state, final Level level, final BlockPos pos, final Entity entity, final InsideBlockEffectApplier applier, final boolean p) {
			entity.makeStuckInBlock(state, new Vec3(0.45D, 0.25D, 0.45D));
		}
	}

	/**
	 * Automated Treetap & Bucket: place adjacent to an IR³ Hevea sap log ({@code ModBlocks.RUBBER_LOG_SAP})
	 * to slowly collect IR³ Rubber Resin passively! Right-click to harvest collected resin.
	 */
	public static final class TreetapAndBucketBlock extends HorizontalDirectionalBlock implements IWrenchable {
		public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
		private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0);

		public TreetapAndBucketBlock(final BlockBehaviour.Properties props) {
			super(props);
			this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FILL, 0));
		}

		@Override
		protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING, FILL);
		}

		@Override
		public BlockState getStateForPlacement(final BlockPlaceContext context) {
			return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		}

		@Override
		protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final net.minecraft.util.RandomSource random) {
			int fill = state.getValue(FILL);
			if (fill >= 4) return;
			boolean nearHevea = false;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockState nb = level.getBlockState(pos.relative(d));
				if (nb.is(ModBlocks.RUBBER_LOG_SAP) || nb.is(ModBlocks.RUBBER_LOG)) {
					nearHevea = true;
					break;
				}
			}
			if (nearHevea && random.nextInt(3) == 0) {
				level.setBlock(pos, state.setValue(FILL, fill + 1), Block.UPDATE_ALL);
			}
		}

		@Override
		protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
			int fill = state.getValue(FILL);
			if (!level.isClientSide() && fill > 0) {
				level.setBlock(pos, state.setValue(FILL, 0), Block.UPDATE_ALL);
				player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.RUBBER_RESIN, fill), Prediction.SERVER_ONLY);
				level.playSound(null, pos, Ic2Sounds.TREETAP, SoundSource.BLOCKS, 0.9F, 1.0F);
				player.sendOverlayMessage(Component.literal("Collected " + fill + "x Rubber Resin!").withStyle(ChatFormatting.GOLD));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}

		@Override
		public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
			int fill = state.getValue(FILL);
			if (fill > 0) {
				level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(ModItems.RUBBER_RESIN, fill)));
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
			return true;
		}
	}

	/** Decorative IC2 Planter Pot: supports IC2 Crop Sticks placed on top! */
	public static final class PlanterPotBlock extends Block {
		private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 15.0, 15.0);

		public PlanterPotBlock(final BlockBehaviour.Properties props) {
			super(props);
		}

		@Override
		protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
			return SHAPE;
		}
	}

	/** Placeable IC2 Cakes (Chocolate, Coffee, Honey, Lemon) with classic IC2 slice effects! */
	public static final class Ic2CakeBlock extends CakeBlock {
		public enum Flavor {
			CHOCOLATE, COFFEE, HONEY, LEMON
		}

		private final Flavor flavor;

		public Ic2CakeBlock(final Flavor flavor, final BlockBehaviour.Properties props) {
			super(props);
			this.flavor = flavor;
		}

		@Override
		protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
			InteractionResult res = super.useWithoutItem(state, level, pos, player, hit);
			if (res.consumesAction() && !level.isClientSide()) {
				switch (this.flavor) {
					case CHOCOLATE -> player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0));
					case COFFEE -> player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
					case HONEY -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
					case LEMON -> {
						player.removeEffect(MobEffects.POISON);
						player.removeEffect(MobEffects.NAUSEA);
						player.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 0));
					}
				}
			}
			return res;
		}
	}

	/** Helper for checking if a block is a Steam Reactor Chamber (also expands Nuclear/Steam Reactors!). */
	public static boolean isAnyChamber(final BlockState state) {
		return state.is(Ic2Blocks.REACTOR_CHAMBER) || state.is(Ic2Blocks.STEAM_REACTOR_CHAMBER);
	}
}
