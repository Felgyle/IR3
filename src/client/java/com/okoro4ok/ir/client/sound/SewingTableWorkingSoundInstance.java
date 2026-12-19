package com.okoro4ok.ir.client.sound;

import com.okoro4ok.ir.registry.ModSounds;
import com.okoro4ok.ir.world.level.block.entity.SewingTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/**
 * Looping, immediately-cancellable client sound instance for an active Sewing Table.
 * Stops itself on the exact tick the table exits its working sound state or is removed.
 */
public final class SewingTableWorkingSoundInstance extends AbstractTickableSoundInstance {
	private final BlockPos pos;

	public SewingTableWorkingSoundInstance(final BlockPos pos) {
		super(ModSounds.SEWING_TABLE_WORKING, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
		this.pos = pos.immutable();
		this.x = pos.getX() + 0.5;
		this.y = pos.getY() + 0.5;
		this.z = pos.getZ() + 0.5;
		this.looping = true;
		this.delay = 0;
		this.volume = 0.75F;
		this.pitch = 1.0F;
	}

	@Override
	public void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null
			|| !(mc.level.getBlockEntity(this.pos) instanceof SewingTableBlockEntity table)
			|| table.isRemoved()
			|| !table.shouldPlayWorkingSound()) {
			this.stop();
		}
	}
}
