package com.okoro4ok.ir.mixin;

import com.okoro4ok.ir.registry.ModAttachments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
public abstract class SlimeTntMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void ir$tickTntSlimeFuse(final CallbackInfo ci) {
		if (!(((Object) this) instanceof Slime self) || self.getClass() != Slime.class || !self.isAlive()) {
			return;
		}
		int fuse = ModAttachments.getSlimeTntFuse(self);
		if (fuse < 0) {
			return;
		}

		Level level = self.level();
		if (level.isClientSide()) {
			level.addParticle(
				ParticleTypes.SMOKE,
				self.getX() + (self.getRandom().nextDouble() - 0.5D) * self.getBbWidth(),
				self.getY() + self.getBbHeight() + 0.1D,
				self.getZ() + (self.getRandom().nextDouble() - 0.5D) * self.getBbWidth(),
				0.0D, 0.04D, 0.0D
			);
			if ((fuse & 1) == 0) {
				level.addParticle(
					ParticleTypes.FLAME,
					self.getX(),
					self.getY() + self.getBbHeight() + 0.08D,
					self.getZ(),
					0.0D, 0.02D, 0.0D
				);
			}
			return;
		}

		int next = fuse - 1;
		if (next <= 0 && level instanceof ServerLevel serverLevel) {
			ModAttachments.setSlimeTntFuse(self, -1);
			ModAttachments.setSlimeHasTnt(self, false);
			float power = 2.0F + self.getSize() * 0.75F;
			serverLevel.explode(
				self,
				self.getX(),
				self.getY() + self.getBbHeight() * 0.5D,
				self.getZ(),
				power,
				Level.ExplosionInteraction.MOB
			);
			self.discard();
		} else {
			ModAttachments.setSlimeTntFuse(self, next);
		}
	}
}
