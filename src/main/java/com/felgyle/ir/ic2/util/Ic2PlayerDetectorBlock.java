package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IWrenchable;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Player Detector: emits full Redstone signal (15) whenever a matching player enters an 8-block radius.
 * Right-click cycles detection mode: All Players / Owner Only / Non-Owners Only!
 */
public class Ic2PlayerDetectorBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 4.0, 13.0);

	public Ic2PlayerDetectorBlock(final BlockBehaviour.Properties properties) {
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
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity placer, final ItemStack stack) {
		if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof Be be) {
			be.setOwner(p.getUUID());
		}
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.PLAYER_DETECTOR ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			be.cycleMode();
			String name = switch (be.getMode()) {
				case 1 -> "Owner Only";
				case 2 -> "Non-Owners Only";
				default -> "All Players";
			};
			player.sendOverlayMessage(Component.literal("Player Detector: " + name).withStyle(ChatFormatting.YELLOW));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		return state.getValue(ACTIVE) ? 15 : 0;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity {
		private @Nullable UUID ownerUuid = null;
		private int mode = 0; // 0=All, 1=Owner Only, 2=Non-Owners Only

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.PLAYER_DETECTOR, pos, state);
		}

		public void setOwner(final UUID id) {
			this.ownerUuid = id;
			this.setChanged();
		}

		public int getMode() {
			return this.mode;
		}

		public void cycleMode() {
			this.mode = (this.mode + 1) % 3;
			this.setChanged();
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel) || serverLevel.getGameTime() % 5 != 0) {
				return;
			}
			AABB area = new AABB(pos).inflate(8.0D);
			boolean detected = false;
			for (ServerPlayer sp : serverLevel.getEntitiesOfClass(ServerPlayer.class, area, p -> p.isAlive() && !p.isSpectator())) {
				boolean isOwner = be.ownerUuid != null && be.ownerUuid.equals(sp.getUUID());
				if (be.mode == 0 || (be.mode == 1 && isOwner) || (be.mode == 2 && !isOwner)) {
					detected = true;
					break;
				}
			}
			if (state.getValue(ACTIVE) != detected) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, detected), Block.UPDATE_ALL);
				serverLevel.updateNeighborsAt(pos, state.getBlock());
			}
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			String raw = input.getStringOr("OwnerUuid", "");
			this.ownerUuid = raw.isEmpty() ? null : UUID.fromString(raw);
			this.mode = Math.floorMod(input.getIntOr("Mode", 0), 3);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			if (this.ownerUuid != null) output.putString("OwnerUuid", this.ownerUuid.toString());
			output.putInt("Mode", this.mode);
		}
	}
}
