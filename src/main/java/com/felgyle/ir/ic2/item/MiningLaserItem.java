package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.block.Ic2IronFurnaceBlockEntity;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Classic IC2 Mining Laser (300,000 EU, MV) with all 7 authentic modes:
 * Mining, Low-Focus, Long-Range, Horizontal, Super-Heat (auto-smelt!), Scatter (9-beam tunnel!), and Explosive.
 */
public class MiningLaserItem extends Item implements IElectricItem, IModeSwitchable {
	public enum Mode {
		MINING("mining", 1250, 12.0D, 12, 14.0F, false, false, false),
		LOW_FOCUS("low_focus", 100, 5.0D, 3, 6.0F, false, false, false),
		LONG_RANGE("long_range", 5000, 40.0D, 32, 20.0F, false, false, false),
		HORIZONTAL("horizontal", 3000, 20.0D, 18, 14.0F, false, false, false),
		SUPER_HEAT("super_heat", 2500, 14.0D, 10, 16.0F, true, false, false),
		SCATTER("scatter", 10000, 14.0D, 8, 12.0F, false, true, false),
		EXPLOSIVE("explosive", 5000, 24.0D, 1, 14.0F, false, false, true);

		final String id;
		final int euCost;
		final double range;
		final int maxBlocks;
		final float entityDamage;
		final boolean superHeat;
		final boolean scatter;
		final boolean explosive;

		Mode(
			final String id,
			final int euCost,
			final double range,
			final int maxBlocks,
			final float entityDamage,
			final boolean superHeat,
			final boolean scatter,
			final boolean explosive
		) {
			this.id = id;
			this.euCost = euCost;
			this.range = range;
			this.maxBlocks = maxBlocks;
			this.entityDamage = entityDamage;
			this.superHeat = superHeat;
			this.scatter = scatter;
			this.explosive = explosive;
		}

		public SoundEvent sound() {
			return switch (this) {
				case LOW_FOCUS -> Ic2Sounds.LASER_LOW_FOCUS;
				case LONG_RANGE -> Ic2Sounds.LASER_LONG_RANGE;
				case SCATTER -> Ic2Sounds.LASER_SCATTER;
				case EXPLOSIVE -> Ic2Sounds.LASER_EXPLOSIVE;
				default -> Ic2Sounds.LASER_NORMAL;
			};
		}

		public static Mode byIndex(final int idx) {
			Mode[] all = values();
			return all[Math.floorMod(idx, all.length)];
		}
	}

	private static final String TAG_MODE = "ic2_laser_mode";
	private static final DustParticleOptions LASER_RED = new DustParticleOptions(0xFF1A1A, 1.0F);
	private static final DustParticleOptions LASER_HEAT = new DustParticleOptions(0xFF8800, 1.15F);
	public static final int MAX_EU = 300_000;

	public MiningLaserItem(final Properties properties) {
		super(properties);
	}

	public static Mode getMode(final ItemStack stack) {
		return Mode.byIndex(EuItemHelper.getCustomInt(stack, TAG_MODE, 0));
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return MAX_EU;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return EuTier.MV;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return 512;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return false;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return EuItemHelper.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return EuItemHelper.getBarColor(stack);
	}

	@Override
	public void switchMode(final ServerPlayer player, final ItemStack stack) {
		Mode next = Mode.byIndex(getMode(stack).ordinal() + 1);
		EuItemHelper.setCustomInt(stack, TAG_MODE, next.ordinal());
		player.sendOverlayMessage(
			Component.translatable("message.ir.ic2.laser_mode", Component.translatable("mode.ir.ic2.laser." + next.id))
				.withStyle(ChatFormatting.RED)
		);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		Mode mode = getMode(stack);
		boolean creative = player.getAbilities().instabuild;
		if (!creative && EuItemHelper.getEu(stack) < mode.euCost) {
			return InteractionResult.FAIL;
		}
		if (level instanceof ServerLevel serverLevel) {
			if (!creative) {
				EuItemHelper.useEu(stack, mode.euCost);
			}
			serverLevel.playSound(null, player.blockPosition(), mode.sound(), SoundSource.PLAYERS, 0.9F, 1.0F);

			Vec3 eyePos = player.getEyePosition();
			Vec3 look = player.getLookAngle();
			if (mode == Mode.HORIZONTAL) {
				Vec3 flat = new Vec3(look.x, 0.0D, look.z);
				look = flat.lengthSqr() > 1.0E-4 ? flat.normalize() : Vec3.directionFromRotation(0.0F, player.getYRot());
			}

			if (mode.scatter) {
				// 3x3 cone of 9 beams!
				Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
				if (right.lengthSqr() < 1.0E-4) {
					right = new Vec3(1.0D, 0.0D, 0.0D);
				} else {
					right = right.normalize();
				}
				Vec3 up = right.cross(look).normalize();
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = -1; dy <= 1; dy++) {
						Vec3 dir = look.add(right.scale(dx * 0.14D)).add(up.scale(dy * 0.14D)).normalize();
						fireBeam(serverLevel, player, eyePos, dir, mode);
					}
				}
			} else {
				fireBeam(serverLevel, player, eyePos, look, mode);
			}
			player.getCooldowns().addCooldown(stack, 6);
		}
		return InteractionResult.SUCCESS;
	}

	private static void fireBeam(
		final ServerLevel level,
		final Player shooter,
		final Vec3 start,
		final Vec3 direction,
		final Mode mode
	) {
		DustParticleOptions beamParticle = mode.superHeat ? LASER_HEAT : LASER_RED;
		int blocksBroken = 0;
		Set<BlockPos> hitPositions = new HashSet<>();
		Set<Integer> hitEntities = new HashSet<>();
		double step = 0.45D;

		for (double dist = 0.8D; dist <= mode.range; dist += step) {
			Vec3 p = start.add(direction.scale(dist));
			if ((int) (dist / step) % 2 == 0) {
				level.sendParticles(beamParticle, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
			}

			// Damage entities along beam
			AABB box = new AABB(p.x - 0.35, p.y - 0.35, p.z - 0.35, p.x + 0.35, p.y + 0.35, p.z + 0.35);
			List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != shooter && e.isAlive());
			for (LivingEntity target : entities) {
				if (hitEntities.add(target.getId())) {
					target.hurtServer(level, level.damageSources().playerAttack(shooter), mode.entityDamage);
					if (mode.superHeat) {
						target.igniteForSeconds(6);
					}
				}
			}

			BlockPos bp = BlockPos.containing(p);
			if (!hitPositions.add(bp)) {
				continue;
			}
			BlockState state = level.getBlockState(bp);
			if (state.isAir() || state.getFluidState().isSource()) {
				continue;
			}
			float hardness = state.getDestroySpeed(level, bp);
			if (hardness < 0.0F || hardness > 50.0F || state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN)) {
				// Indestructible / Obsidian stops the laser!
				level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 4, 0.1, 0.1, 0.1, 0.02);
				break;
			}

			if (mode.explosive) {
				level.explode(shooter, p.x, p.y, p.z, 3.2F, Level.ExplosionInteraction.TNT);
				break;
			}

			if (mode.superHeat) {
				ItemStack blockItem = new ItemStack(state.getBlock().asItem());
				ItemStack smelted = Ic2IronFurnaceBlockEntity.resolveSmeltResult(level, blockItem);
				level.removeBlock(bp, false);
				if (!smelted.isEmpty()) {
					Block.popResource(level, bp, smelted);
				} else {
					Block.dropResources(state, level, bp, null, shooter, ItemStack.EMPTY);
				}
				level.sendParticles(ParticleTypes.FLAME, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
			} else {
				level.destroyBlock(bp, true, shooter);
			}

			blocksBroken++;
			if (blocksBroken >= mode.maxBlocks) {
				break;
			}
		}
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		Mode mode = getMode(stack);
		tooltipAdder.accept(
			Component.translatable("message.ir.ic2.laser_mode", Component.translatable("mode.ir.ic2.laser." + mode.id))
				.withStyle(ChatFormatting.GRAY)
		);
	}
}
