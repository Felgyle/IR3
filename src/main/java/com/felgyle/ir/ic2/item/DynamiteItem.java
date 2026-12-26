package com.felgyle.ir.ic2.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Classic IC2 Dynamite & Sticky Dynamite:
 * Throws a fast charge along look direction and blasts a tight mining crater (power 2.1, Sticky Dynamite stays locked to impact wall!).
 */
public class DynamiteItem extends Item {
	private final boolean sticky;

	public DynamiteItem(final Properties properties, final boolean sticky) {
		super(properties);
		this.sticky = sticky;
	}

	public boolean isSticky() {
		return this.sticky;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (level instanceof ServerLevel serverLevel) {
			Vec3 start = player.getEyePosition();
			Vec3 end = start.add(player.getLookAngle().scale(this.sticky ? 16.0D : 12.0D));
			BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			Vec3 impact = hit.getType() == HitResult.Type.BLOCK
				? (this.sticky ? hit.getLocation() : Vec3.atCenterOf(hit.getBlockPos().relative(hit.getDirection())))
				: end;
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
			}
			serverLevel.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F, 0.9F);
			serverLevel.sendParticles(ParticleTypes.SMOKE, impact.x, impact.y, impact.z, 8, 0.2, 0.2, 0.2, 0.03);
			serverLevel.explode(player, impact.x, impact.y, impact.z, this.sticky ? 2.4F : 2.1F, false, Level.ExplosionInteraction.TNT);
			player.getCooldowns().addCooldown(held, 12);
		}
		return InteractionResult.SUCCESS;
	}
}
