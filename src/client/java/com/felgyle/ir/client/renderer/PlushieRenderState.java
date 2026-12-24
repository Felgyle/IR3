package com.felgyle.ir.client.renderer;

import com.felgyle.ir.world.level.block.PlushiePose;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * Render state extracted for a placed player Plushie block entity.
 */
public class PlushieRenderState extends BlockEntityRenderState {
	public Direction facing = Direction.NORTH;
	public PlushiePose pose = PlushiePose.SIT_DOWN;
	public boolean showCape = true;
	public @Nullable ResolvableProfile ownerProfile;
	public long lastTapClientMs = 0L;
}
