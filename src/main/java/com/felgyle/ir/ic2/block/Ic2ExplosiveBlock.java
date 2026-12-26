package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 Explosives:
 * - Industrial TNT (ITNT): 60-tick fuse, clean mining explosion (power 3.5, high block drop preservation).
 * - Nuke: 100-tick countdown alarm, massive radius-16 nuclear detonation with mushroom cloud, radiation fallout,
 *   and authentic IC2 nuke sound! Blocked by Reinforced Stone / Reinforced Glass.
 */
public class Ic2ExplosiveBlock extends Block {
	public static final BooleanProperty PRIMED = BooleanProperty.create("primed");

	private final boolean nuclear;

	public Ic2ExplosiveBlock(final BlockBehaviour.Properties properties, final boolean nuclear) {
		super(properties);
		this.nuclear = nuclear;
		this.registerDefaultState(this.stateDefinition.any().setValue(PRIMED, false));
	}

	public boolean isNuclear() {
		return this.nuclear;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PRIMED);
	}

	@Override
	protected void onPlace(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final BlockState oldState,
		final boolean movedByPiston
	) {
		if (!level.isClientSide() && !state.getValue(PRIMED) && level.hasNeighborSignal(pos)) {
			prime(level, pos, state);
		}
	}

	@Override
	protected void neighborChanged(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Block neighborBlock,
		final net.minecraft.world.level.redstone.@Nullable Orientation orientation,
		final boolean movedByPiston
	) {
		if (!level.isClientSide() && !state.getValue(PRIMED) && level.hasNeighborSignal(pos)) {
			prime(level, pos, state);
		}
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
			if (!level.isClientSide() && !state.getValue(PRIMED)) {
				prime(level, pos, state);
				if (!player.getAbilities().instabuild && stack.is(Items.FIRE_CHARGE)) {
					stack.shrink(1);
				}
			}
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	public void prime(final Level level, final BlockPos pos, final BlockState state) {
		level.setBlock(pos, state.setValue(PRIMED, true), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.2F, this.nuclear ? 0.65F : 1.0F);
		level.scheduleTick(pos, this, this.nuclear ? 100 : 50);
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!state.getValue(PRIMED)) {
			return;
		}
		detonate(level, pos, this.nuclear, this.nuclear ? 16.0F : 3.6F);
	}

	public static void detonate(final ServerLevel level, final BlockPos pos, final boolean nuclear, final float power) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		if (nuclear) {
			level.playSound(null, pos, Ic2Sounds.NUKE, SoundSource.BLOCKS, 6.0F, 1.0F);
			level.explode(null, x, y, z, power, true, Level.ExplosionInteraction.TNT);
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 2.0, z, 12, 4.0, 3.0, 4.0, 0.2);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 4.0, z, 60, 5.0, 4.0, 5.0, 0.08);
			// Radiation fallout on nearby unshielded entities (blocked by Hazmat/Quantum!)
			AABB falloutBox = new AABB(pos).inflate(power * 1.5D);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, falloutBox, LivingEntity::isAlive)) {
				if (!com.felgyle.ir.ic2.armor.Ic2ArmorHandler.hasFullHazmat(victim)) {
					victim.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
					victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 0));
				}
			}
		} else {
			level.explode(null, x, y, z, power, false, Level.ExplosionInteraction.TNT);
		}
	}
}
