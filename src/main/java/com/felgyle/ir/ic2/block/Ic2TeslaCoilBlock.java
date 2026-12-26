package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Tesla Coil (MV/HV perimeter defense):
 * When powered by Redstone and charged (>= 5,000 EU), zaps hostile mobs within 5 blocks for 12 electric damage!
 */
public class Ic2TeslaCoilBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2TeslaCoilBlock(final BlockBehaviour.Properties properties) {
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
		return new Ic2TeslaCoilBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.TESLA_COIL) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2TeslaCoilBlockEntity.serverTick(lvl, p, st, (Ic2TeslaCoilBlockEntity) be);
	}

	public static class Ic2TeslaCoilBlockEntity extends BlockEntity implements IEuSink, IEuInspectable {
		public static final int MAX_ENERGY = 20_000;
		public static final int ZAP_COST = 5_000;
		private int storedEu = 0;
		private int cooldown = 0;

		public Ic2TeslaCoilBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.TESLA_COIL, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TeslaCoilBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean armed = serverLevel.hasNeighborSignal(pos) && be.storedEu >= ZAP_COST;
			if (state.getValue(ACTIVE) != armed) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, armed), Block.UPDATE_ALL);
			}
			if (be.cooldown > 0) {
				be.cooldown--;
				return;
			}
			if (!armed) {
				return;
			}
			AABB zone = new AABB(pos).inflate(5.0D);
			List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
				LivingEntity.class,
				zone,
				e -> e.isAlive() && e instanceof Enemy && !Ic2ArmorHandler.hasFullHazmat(e)
			);
			if (!targets.isEmpty()) {
				LivingEntity target = targets.getFirst();
				be.storedEu -= ZAP_COST;
				be.cooldown = 20;
				be.setChanged();
				target.hurtServer(serverLevel, serverLevel.damageSources().lightningBolt(), 12.0F);
				serverLevel.playSound(null, pos, Ic2Sounds.OVERLOAD, SoundSource.BLOCKS, 0.85F, 1.4F);
				serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.3, 0.5, 0.3, 0.12);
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
			return EuTier.HV.maxPacket();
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
			return Component.literal(String.format("Tesla Coil | %,d / %,d EU (HV)", this.storedEu, MAX_ENERGY)).withStyle(EuTier.HV.color());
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
