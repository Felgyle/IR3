package com.okoro4ok.ir.registry;

import com.okoro4ok.ir.IndustrialReNew;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registers custom particle types for Industrial ReNew.
 */
public final class ModParticles {
	public static final SimpleParticleType RUBBER_LEAVES = Registry.register(
		BuiltInRegistries.PARTICLE_TYPE,
		IndustrialReNew.id("rubber_leaves"),
		FabricParticleTypes.simple(false)
	);

	private ModParticles() {
	}

	public static void initialize() {
	}
}
