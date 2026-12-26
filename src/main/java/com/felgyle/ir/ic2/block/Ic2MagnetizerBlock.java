package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.armor.Ic2ElectricArmorItem;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Magnetizer (LV): magnetizes an adjacent/above vertical column of up to 20 {@code ir:iron_fence} blocks
 * into a high-speed magnetic elevator for players wearing metal boots!
 */
public class Ic2MagnetizerBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2MagnetizerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2MagnetizerBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.MAGNETIZER) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2MagnetizerBlockEntity.serverTick(lvl, p, st, (Ic2MagnetizerBlockEntity) be);
	}

	public static class Ic2MagnetizerBlockEntity extends BlockEntity implements IEuSink, IEuInspectable {
		public static final int MAX_ENERGY = 2_000;
		private int storedEu = 0;
		private int soundTimer = 0;

		public Ic2MagnetizerBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.MAGNETIZER, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2MagnetizerBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean active = be.storedEu >= 2;
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (!active) {
				return;
			}

			// Find attached Iron Fence column (above or beside up to 20 blocks tall)
			BlockPos baseFence = null;
			if (serverLevel.getBlockState(pos.above()).is(Ic2Blocks.IRON_FENCE)) {
				baseFence = pos.above();
			} else {
				for (Direction dir : Direction.Plane.HORIZONTAL) {
					if (serverLevel.getBlockState(pos.relative(dir)).is(Ic2Blocks.IRON_FENCE)) {
						baseFence = pos.relative(dir);
						break;
					}
				}
			}
			if (baseFence == null) {
				return;
			}

			int topY = baseFence.getY();
			while (topY < baseFence.getY() + 20 && serverLevel.getBlockState(new BlockPos(baseFence.getX(), topY + 1, baseFence.getZ())).is(Ic2Blocks.IRON_FENCE)) {
				topY++;
			}

			AABB shaft = new AABB(baseFence.getX() - 0.5, baseFence.getY(), baseFence.getZ() - 0.5,
				baseFence.getX() + 1.5, topY + 1.5, baseFence.getZ() + 1.5);
			List<ServerPlayer> riders = serverLevel.getEntitiesOfClass(ServerPlayer.class, shaft, p -> p.isAlive() && hasMetalBoots(p));
			if (!riders.isEmpty()) {
				be.storedEu = Math.max(0, be.storedEu - 2);
				be.setChanged();
				for (ServerPlayer player : riders) {
					boolean jump = Ic2ArmorHandler.getInput(player.getUUID()).jumpHeld();
					double vy = player.isShiftKeyDown() ? -0.35D : (jump ? 0.52D : 0.08D);
					Vec3 v = player.getDeltaMovement();
					player.setDeltaMovement(v.x * 0.7D, vy, v.z * 0.7D);
					player.resetFallDistance();
					if (player.connection != null) {
						player.connection.resetFlyingTicks();
					}
				}
				if (be.soundTimer <= 0) {
					serverLevel.playSound(null, pos, Ic2Sounds.MAGNETIZER, SoundSource.BLOCKS, 0.35F, 1.0F);
					be.soundTimer = 40;
				} else {
					be.soundTimer--;
				}
			}
		}

		private static boolean hasMetalBoots(final Player player) {
			ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
			return feet.is(Items.IRON_BOOTS) || feet.is(Items.GOLDEN_BOOTS) || feet.is(Items.CHAINMAIL_BOOTS)
				|| feet.is(Items.NETHERITE_BOOTS) || feet.is(Ic2Items.COMPOSITE_BOOTS) || feet.is(Ic2Items.STATIC_BOOTS)
				|| feet.getItem() instanceof Ic2ElectricArmorItem;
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
			return Component.literal(String.format("Magnetizer | %,d / %,d EU (LV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.LV.color());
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
