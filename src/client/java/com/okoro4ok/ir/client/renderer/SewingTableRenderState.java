package com.okoro4ok.ir.client.renderer;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

/**
 * Render state for the Sewing Table block entity holding facing direction and spool rotation angle.
 */
public class SewingTableRenderState extends BlockEntityRenderState {
	public Direction facing = Direction.NORTH;
	public float spinAngle = 0.0F;
}
