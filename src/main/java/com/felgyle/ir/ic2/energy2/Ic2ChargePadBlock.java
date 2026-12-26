package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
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
 * IC2 Classic Charge Pads (Static LV, Crystalizor MV, Lapotronic HV, Fission EV):
 * standing on the pad rapidly recharges ALL electric armor, jetpacks, tools, and batteries in the player's inventory!
 */
public class Ic2ChargePadBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);

	public enum PadTier {
		STATIC("charge_pad_static", EuTier.LV, 40_000, 64),
		CRYSTALIZOR("charge_pad_crystalizor", EuTier.MV, 600_000, 256),
		LAPOTRONIC("charge_pad_lapotronic", EuTier.HV, 10_000_000, 1024),
		FISSION("charge_pad_fission", EuTier.EV, 40_000_000, 4096);

		public final String id;
		public final EuTier tier;
		public final int capacity;
		public final int rate;

		PadTier(final String id, final EuTier tier, final int capacity, final int rate) {
			this.id = id;
			this.tier = tier;
			this.capacity = capacity;
			this.rate = rate;
		}
	}

	private final PadTier padTier;

	public Ic2ChargePadBlock(final PadTier padTier, final BlockBehaviour.Properties properties) {
		super(properties);
		this.padTier = padTier;
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	public PadTier getPadTier() {
		return this.padTier;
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
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.CHARGE_PAD ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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
			super(Ic2BlockEntities.CHARGE_PAD, pos, state);
		}

		public PadTier getPadTier() {
			if (this.getBlockState().getBlock() instanceof Ic2ChargePadBlock b) {
				return b.getPadTier();
			}
			return PadTier.STATIC;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			PadTier pt = be.getPadTier();
			boolean charging = false;
			if (be.storedEu > 0) {
				AABB padBox = new AABB(pos.getX(), pos.getY() + 0.15, pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.6, pos.getZ() + 1.0);
				for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, padBox, ServerPlayer::isAlive)) {
					int budget = Math.min(be.storedEu, pt.rate);
					int spent = chargePlayer(player, budget, pt.tier.level());
					if (spent > 0) {
						be.storedEu -= spent;
						charging = true;
						be.setChanged();
						if (serverLevel.getGameTime() % 4 == 0) {
							serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.4, player.getZ(), 4, 0.3, 0.4, 0.3, 0.04);
						}
					}
				}
			}
			if (state.getValue(ACTIVE) != charging) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, charging), Block.UPDATE_ALL);
			}
		}

		private static int chargePlayer(final ServerPlayer player, final int maxBudget, final int tier) {
			int remaining = maxBudget;
			int total = 0;
			for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				if (remaining <= 0) break;
				ItemStack st = player.getItemBySlot(slot);
				if (!st.isEmpty() && st.getItem() instanceof IElectricItem) {
					int added = EuItemHelper.charge(st, remaining, tier, false);
					remaining -= added;
					total += added;
				}
			}
			for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
				ItemStack st = player.getInventory().getItem(i);
				if (!st.isEmpty() && st.getItem() instanceof IElectricItem) {
					int added = EuItemHelper.charge(st, remaining, tier, false);
					remaining -= added;
					total += added;
				}
			}
			return total;
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return side != Direction.UP;
		}

		@Override
		public boolean acceptsEuFrom(final Direction side) {
			return side != Direction.UP;
		}

		@Override
		public int getMaxInputPacket() {
			return this.getPadTier().tier.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, this.getPadTier().capacity - this.storedEu);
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
			PadTier pt = this.getPadTier();
			return Component.literal(String.format(
				"Charge Pad (%s) | %,d / %,d EU | Rate: %d EU/t",
				pt.tier.shortName(), this.storedEu, pt.capacity, pt.rate
			)).withStyle(pt.tier.color());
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
