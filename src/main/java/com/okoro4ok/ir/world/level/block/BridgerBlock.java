package com.okoro4ok.ir.world.level.block;

import com.okoro4ok.ir.registry.ModBlocks;
import com.okoro4ok.ir.world.level.block.entity.BridgerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * FalseBook-inspired Redstone Bridger:
 * Place [Block][Bridger][Block] on one side and a matching [Block][Bridger][Block] facing back on the opposite side
 * at the exact same Y height (up to 64 blocks gap). Power with redstone or right-click to extend/retract a 3-wide bridge!
 * Generated bridge blocks mine at their normal vanilla speed and never drop items (zero duplication).
 */
public class BridgerBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	public static final BooleanProperty BUILDING = BooleanProperty.create("building");
	public static final int MAX_BRIDGE_LENGTH = 64;
	private static final int BUILD_ANIM_TICKS = 20;

	public BridgerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(ACTIVE, false)
				.setValue(BUILDING, false)
		);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE, BUILDING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		// Top arrow & front bridge emblem point forward in the direction the player is looking across the gap!
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection())
			.setValue(ACTIVE, false)
			.setValue(BUILDING, false);
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(BUILDING)) {
			level.setBlock(pos, state.setValue(BUILDING, false), Block.UPDATE_ALL);
		}
	}

	@Override
	public BridgerBlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new BridgerBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (level instanceof ServerLevel serverLevel && serverLevel.getBlockEntity(pos) instanceof BridgerBlockEntity be) {
			boolean currentlyActive = state.getValue(ACTIVE);
			if (currentlyActive) {
				be.setManualActive(false);
				this.retractBridge(serverLevel, pos, state, true);
			} else {
				if (this.tryExtendBridge(serverLevel, pos, state, true)) {
					be.setManualActive(true);
				} else {
					serverLevel.playSound(null, pos, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.7F, 1.0F);
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && level instanceof ServerLevel serverLevel) {
			this.updateFromRedstone(serverLevel, pos, state);
		}
	}

	@Override
	protected void neighborChanged(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Block neighborBlock,
		final @Nullable Orientation orientation,
		final boolean movedByPiston
	) {
		if (level instanceof ServerLevel serverLevel) {
			this.updateFromRedstone(serverLevel, pos, state);
		}
	}

	private void updateFromRedstone(final ServerLevel level, final BlockPos pos, final BlockState state) {
		boolean powered = level.hasNeighborSignal(pos);
		boolean active = state.getValue(ACTIVE);
		BridgerBlockEntity be = level.getBlockEntity(pos) instanceof BridgerBlockEntity b ? b : null;

		if (powered) {
			if (!active) {
				this.tryExtendBridge(level, pos, state, false);
			}
			return;
		}

		// Unpowered on this end: only retract if neither end is powered and manual toggle isn't holding it on
		if (active && (be == null || !be.isManualActive())) {
			BlockPos partnerPos = be != null ? be.getPartnerPos() : null;
			boolean partnerPowered = partnerPos != null
				&& level.isLoaded(partnerPos)
				&& level.getBlockState(partnerPos).is(ModBlocks.BRIDGER)
				&& level.hasNeighborSignal(partnerPos);
			boolean partnerManual = partnerPos != null
				&& level.getBlockEntity(partnerPos) instanceof BridgerBlockEntity pbe
				&& pbe.isManualActive();
			if (!partnerPowered && !partnerManual) {
				this.retractBridge(level, pos, state, true);
			}
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		// Retract any bridge owned by this Bridger when broken (never leave orphaned dupable blocks!)
		if (state.getValue(ACTIVE)) {
			this.retractOrphanedBridgeOnBreak(level, pos, state);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	private void retractOrphanedBridgeOnBreak(final ServerLevel level, final BlockPos pos, final BlockState oldState) {
		Direction facing = oldState.getValue(FACING);
		Direction left = facing.getCounterClockWise();
		Direction right = facing.getClockWise();
		// Scan along facing up to MAX_BRIDGE_LENGTH + 1 to find partner and clear any generated bridge blocks
		BlockPos partnerPos = null;
		for (int step = 2; step <= MAX_BRIDGE_LENGTH + 1; step++) {
			BlockPos candidate = pos.relative(facing, step);
			if (!level.isLoaded(candidate)) {
				break;
			}
			BlockState cs = level.getBlockState(candidate);
			if (cs.is(ModBlocks.BRIDGER) && cs.getValue(FACING) == facing.getOpposite()) {
				partnerPos = candidate;
				break;
			}
		}
		if (partnerPos != null) {
			int gap = Math.abs(partnerPos.getX() - pos.getX()) + Math.abs(partnerPos.getZ() - pos.getZ()) - 1;
			for (int d = 1; d <= gap; d++) {
				BlockPos center = pos.relative(facing, d);
				clearGeneratedBlock(level, center);
				clearGeneratedBlock(level, center.relative(left));
				clearGeneratedBlock(level, center.relative(right));
			}
			BlockState pState = level.getBlockState(partnerPos);
			if (pState.is(ModBlocks.BRIDGER) && (pState.getValue(ACTIVE) || pState.getValue(BUILDING))) {
				level.setBlock(partnerPos, pState.setValue(ACTIVE, false).setValue(BUILDING, false), Block.UPDATE_ALL);
			}
			if (level.getBlockEntity(partnerPos) instanceof BridgerBlockEntity pbe) {
				pbe.clearPlacedBlocks();
				pbe.setPartnerPos(null);
				pbe.setManualActive(false);
			}
		}
	}

	public boolean tryExtendBridge(final ServerLevel level, final BlockPos pos, final BlockState state, final boolean manual) {
		Direction facing = state.getValue(FACING);
		BlockState bridgeMaterial = getFlankMaterial(level, pos, facing);
		if (bridgeMaterial == null) {
			return false;
		}

		BlockPos partnerPos = findMatchingPartner(level, pos, facing, bridgeMaterial.getBlock());
		if (partnerPos == null) {
			return false;
		}

		int gap = Math.abs(partnerPos.getX() - pos.getX()) + Math.abs(partnerPos.getZ() - pos.getZ()) - 1;
		if (gap < 1 || gap > MAX_BRIDGE_LENGTH) {
			return false;
		}

		Direction left = facing.getCounterClockWise();
		Direction right = facing.getClockWise();
		List<BlockPos> placed = new ArrayList<>(gap * 3);

		for (int d = 1; d <= gap; d++) {
			BlockPos center = pos.relative(facing, d);
			BlockPos[] row = { center.relative(left), center, center.relative(right) };
			for (BlockPos target : row) {
				BlockState existing = level.getBlockState(target);
				if (canReplaceForBridge(existing) || BridgerBlockManager.isGenerated(level, target)) {
					level.setBlock(target, bridgeMaterial, Block.UPDATE_ALL);
					BridgerBlockManager.markGenerated(level, target);
					placed.add(target.immutable());
				}
			}
		}

		// Activate BOTH Bridgers with one-shot building animation (20 ticks -> then transitions to slow glow wave!)
		level.setBlock(pos, state.setValue(ACTIVE, true).setValue(BUILDING, true), Block.UPDATE_ALL);
		level.scheduleTick(pos, this, BUILD_ANIM_TICKS);
		BlockState partnerState = level.getBlockState(partnerPos);
		if (partnerState.is(ModBlocks.BRIDGER)) {
			level.setBlock(partnerPos, partnerState.setValue(ACTIVE, true).setValue(BUILDING, true), Block.UPDATE_ALL);
			level.scheduleTick(partnerPos, this, BUILD_ANIM_TICKS);
		}
		if (level.getBlockEntity(pos) instanceof BridgerBlockEntity be) {
			be.setPartnerPos(partnerPos);
			be.setPlacedBlocks(placed);
			if (manual) {
				be.setManualActive(true);
			}
		}
		if (level.getBlockEntity(partnerPos) instanceof BridgerBlockEntity pbe) {
			pbe.setPartnerPos(pos);
			pbe.setPlacedBlocks(placed);
			if (manual) {
				pbe.setManualActive(true);
			}
		}

		level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.65F, 1.15F);
		level.playSound(null, partnerPos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.55F, 1.15F);
		return true;
	}

	public void retractBridge(final ServerLevel level, final BlockPos pos, final BlockState state, final boolean playSound) {
		BlockPos partnerPos = null;
		List<BlockPos> toClear = new ArrayList<>();

		if (level.getBlockEntity(pos) instanceof BridgerBlockEntity be) {
			partnerPos = be.getPartnerPos();
			toClear.addAll(be.getPlacedBlocks());
			be.clearPlacedBlocks();
			be.setPartnerPos(null);
			be.setManualActive(false);
		}
		if (partnerPos != null && level.isLoaded(partnerPos) && level.getBlockEntity(partnerPos) instanceof BridgerBlockEntity pbe) {
			if (toClear.isEmpty()) {
				toClear.addAll(pbe.getPlacedBlocks());
			}
			pbe.clearPlacedBlocks();
			pbe.setPartnerPos(null);
			pbe.setManualActive(false);
		}

		for (BlockPos p : toClear) {
			clearGeneratedBlock(level, p);
		}

		if (level.getBlockState(pos).is(ModBlocks.BRIDGER)
			&& (level.getBlockState(pos).getValue(ACTIVE) || level.getBlockState(pos).getValue(BUILDING))) {
			level.setBlock(pos, level.getBlockState(pos).setValue(ACTIVE, false).setValue(BUILDING, false), Block.UPDATE_ALL);
		}
		if (partnerPos != null && level.isLoaded(partnerPos)) {
			BlockState pState = level.getBlockState(partnerPos);
			if (pState.is(ModBlocks.BRIDGER) && (pState.getValue(ACTIVE) || pState.getValue(BUILDING))) {
				level.setBlock(partnerPos, pState.setValue(ACTIVE, false).setValue(BUILDING, false), Block.UPDATE_ALL);
			}
		}

		if (playSound) {
			level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.65F, 1.05F);
		}
	}

	private static void clearGeneratedBlock(final ServerLevel level, final BlockPos pos) {
		if (BridgerBlockManager.isGenerated(level, pos)) {
			BridgerBlockManager.unmarkGenerated(level, pos);
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	private static boolean canReplaceForBridge(final BlockState state) {
		return state.isAir() || state.canBeReplaced();
	}

	/**
	 * Verifies [Block][Bridger][Block] on one end: both flank blocks must be the exact same valid buildable block.
	 */
	public static @Nullable BlockState getFlankMaterial(final ServerLevel level, final BlockPos pos, final Direction facing) {
		BlockPos leftPos = pos.relative(facing.getCounterClockWise());
		BlockPos rightPos = pos.relative(facing.getClockWise());
		BlockState leftState = level.getBlockState(leftPos);
		BlockState rightState = level.getBlockState(rightPos);
		if (leftState.getBlock() != rightState.getBlock()) {
			return null;
		}
		if (!isValidBridgeMaterial(level, leftPos, leftState)) {
			return null;
		}
		return leftState.equals(rightState) ? leftState : leftState.getBlock().defaultBlockState();
	}

	public static boolean isValidBridgeMaterial(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (state.isAir() || state.canBeReplaced() || state.is(ModBlocks.BRIDGER)) {
			return false;
		}
		// Never allow tile-entity blocks (chests, shulkers, spawners, furnaces) or unbreakable blocks (bedrock, barriers)
		if (state.getBlock() instanceof EntityBlock) {
			return false;
		}
		if (state.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}
		return true;
	}

	/**
	 * Scans straight ahead at the exact same Y height (up to MAX_BRIDGE_LENGTH = 64 gap blocks)
	 * for a partner Bridger facing back toward us with the exact same flank block material!
	 */
	public static @Nullable BlockPos findMatchingPartner(
		final ServerLevel level,
		final BlockPos pos,
		final Direction facing,
		final Block requiredMaterial
	) {
		Direction opposite = facing.getOpposite();
		for (int step = 2; step <= MAX_BRIDGE_LENGTH + 1; step++) {
			BlockPos candidate = pos.relative(facing, step);
			if (!level.isLoaded(candidate)) {
				break;
			}
			BlockState cs = level.getBlockState(candidate);
			if (!cs.is(ModBlocks.BRIDGER)) {
				continue;
			}
			if (cs.getValue(FACING) != opposite) {
				continue;
			}
			BlockState partnerMat = getFlankMaterial(level, candidate, opposite);
			if (partnerMat != null && partnerMat.getBlock() == requiredMaterial) {
				return candidate.immutable();
			}
		}
		return null;
	}
}
